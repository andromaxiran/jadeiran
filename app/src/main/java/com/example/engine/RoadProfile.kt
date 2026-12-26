package com.example.engine

import com.example.data.IranEnvironment
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.sin

/**
 * Shared deterministic hill & valley elevation curve used on both CPU (physics, camera pitch,
 * rigid cars/signs/pedestrians) and GPU vertex shaders (road strips, sidewalks, shadows, potholes).
 *
 * All phases are reduced modulo 2*PI in Double precision so hills remain butter-smooth with zero
 * jitter even after driving hundreds of kilometers.
 */
object RoadProfile {
    const val TWO_PI_D = 2.0 * PI

    data class WaveParams(
        val a1: Float,
        val f1: Float,
        val a2: Float,
        val f2: Float,
        val p2Offset: Double = 1.15,
    )

    fun paramsFor(env: IranEnvironment): WaveParams = when (env) {
        // Gentle highway overpasses & dips in Tehran Hemmat (±7.4m peak-to-trough, ~7.8° max grade)
        IranEnvironment.TEHRAN_HEMMAT -> WaveParams(
            a1 = 2.7f, f1 = (TWO_PI_D / 205.0).toFloat(),
            a2 = 1.1f, f2 = (TWO_PI_D / 112.0).toFloat(),
        )
        // Dramatic rolling mountain climbs & descents on Chalus Road (±11.6m peak-to-trough, ~11.6° max grade)
        IranEnvironment.CHALUS_ROAD -> WaveParams(
            a1 = 4.2f, f1 = (TWO_PI_D / 210.0).toFloat(),
            a2 = 1.6f, f2 = (TWO_PI_D / 114.0).toFloat(),
        )
        // Long sweeping desert swells on Maranjab Desert highway (±9.4m peak-to-trough, ~9° max grade)
        IranEnvironment.MARANJAB_DESERT -> WaveParams(
            a1 = 3.4f, f1 = (TWO_PI_D / 225.0).toFloat(),
            a2 = 1.3f, f2 = (TWO_PI_D / 122.0).toFloat(),
        )
    }

    /** Phase angles reduced modulo 2*PI in Double precision for the vertex shader. */
    fun phaseAngles(distExact: Double, env: IranEnvironment): Pair<Float, Float> {
        val p = paramsFor(env)
        val p1 = (((distExact * p.f1.toDouble()) % TWO_PI_D) + TWO_PI_D) % TWO_PI_D
        val p2 = (((distExact * p.f2.toDouble() + p.p2Offset) % TWO_PI_D) + TWO_PI_D) % TWO_PI_D
        return p1.toFloat() to p2.toFloat()
    }

    /**
     * Vertical offset relative to the player car (relZ = 0 always returns 0f).
     * Negative relZ is ahead of the player (increasing world distance s = distExact - relZ).
     */
    fun relElevation(distExact: Double, relZ: Float, env: IranEnvironment): Float {
        val p = paramsFor(env)
        val (p1, p2) = phaseAngles(distExact, env)
        return (sin(p1 - relZ * p.f1) - sin(p1)) * p.a1 +
            (sin(p2 - relZ * p.f2) - sin(p2)) * p.a2
    }

    /**
     * Derivative d(elevation)/ds at relZ (positive = climbing uphill, negative = descending downhill).
     */
    fun slopeAt(distExact: Double, relZ: Float, env: IranEnvironment): Float {
        val p = paramsFor(env)
        val (p1, p2) = phaseAngles(distExact, env)
        return cos(p1 - relZ * p.f1) * p.a1 * p.f1 +
            cos(p2 - relZ * p.f2) * p.a2 * p.f2
    }

    /** Pitch angle in radians (positive = nose tilted up for uphill). */
    fun pitchRadAt(distExact: Double, relZ: Float, env: IranEnvironment): Float {
        return atan(slopeAt(distExact, relZ, env))
    }

    /** Pitch angle in degrees for OpenGL rotateM around X axis (+X right -> +pitch lifts -Z nose up). */
    fun pitchDegAt(distExact: Double, relZ: Float, env: IranEnvironment): Float {
        return Math.toDegrees(pitchRadAt(distExact, relZ, env).toDouble()).toFloat()
    }
}
