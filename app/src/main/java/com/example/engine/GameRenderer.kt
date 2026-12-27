package com.example.engine

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.data.CarCatalog
import com.example.data.CameraMode
import com.example.data.IranEnvironment
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

enum class RenderSceneMode {
    SHOWROOM,
    HOME_SCENIC,
    RACE,
}

class GameRenderer(
    private val sim: GameSimulation,
    @Volatile var sceneMode: RenderSceneMode = RenderSceneMode.RACE,
    private val context: Context? = null,
) : GLSurfaceView.Renderer {

    private lateinit var litShader: ShaderProgram
    private lateinit var skyShader: ShaderProgram
    private var texShader: ShaderProgram? = null
    private var shadowShader: ShaderProgram? = null

    // Shader locations
    private var uVp = 0; private var uModel = 0; private var uNormal = 0
    private var uHillEnabled = 0; private var uHillA1 = 0; private var uHillF1 = 0; private var uHillP1 = 0
    private var uHillA2 = 0; private var uHillF2 = 0; private var uHillP2 = 0
    private var uSunDir = 0; private var uSunColor = 0; private var uSkyColor = 0
    private var uGroundBounce = 0; private var uFogColor = 0; private var uCameraPos = 0
    private var uFogDensity = 0; private var uSunIntensity = 0; private var uAmbientIntensity = 0
    private var uSpecularStrength = 0
    private var aPos = 0; private var aNormal = 0; private var aColor = 0; private var aEmissive = 0

    private var skyPos = 0
    private var skyTop = 0; private var skyHorizon = 0; private var skySun = 0
    private var skySunPos = 0; private var skyHorizonY = 0
    private var skyAspect = 0; private var skyTime = 0; private var skyStars = 0

    private var tMvp = 0; private var tModel = 0; private var tTex = 0
    private var tFogColor = 0; private var tCamPos = 0; private var tFogDensity = 0
    private var tEmissive = 0; private var tPos = 0; private var tUv = 0

    private var sVp = 0; private var sModel = 0; private var sCamPos = 0
    private var sStrength = 0; private var sPos = 0
    private var sHillEnabled = 0; private var sHillA1 = 0; private var sHillF1 = 0; private var sHillP1 = 0
    private var sHillA2 = 0; private var sHillF2 = 0; private var sHillP2 = 0

    private lateinit var skyQuad: FloatBuffer
    private var signTextures: PersianSignRenderer.TextureBank? = null
    private var shadowQuadBuf: FloatBuffer? = null
    private var pedestrianMeshes: List<PedestrianMeshFactory.PedestrianParts>? = null

    // Matrices
    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val normalMatrix = FloatArray(9)

    // Cached world meshes per environment (4 distinct architectural variants)
    private var loadedEnv: IranEnvironment? = null
    private var roadMesh: GpuMesh? = null
    private var propMeshes: List<GpuMesh>? = null
    private var mountainSnowMesh: GpuMesh? = null
    private var mountainGreenMesh: GpuMesh? = null
    private var mountainDesertMesh: GpuMesh? = null
    private var miladMesh: GpuMesh? = null
    private var gantryMesh: GpuMesh? = null
    private var coinMesh: GpuMesh? = null
    private var nitroCanMesh: GpuMesh? = null
    private var turntableMesh: GpuMesh? = null
    private var homePlazaMesh: GpuMesh? = null
    private var heroDriverParts: PedestrianMeshFactory.PedestrianParts? = null
    private var flameMesh: GpuMesh? = null
    private var potholeMesh: GpuMesh? = null
    private var roadworkMesh: GpuMesh? = null
    private var crosswalkMesh: GpuMesh? = null
    private var birdBodyMesh: GpuMesh? = null
    private var birdWingLeftMesh: GpuMesh? = null
    private var birdWingRightMesh: GpuMesh? = null
    private var airplaneBodyMesh: GpuMesh? = null
    private var airplaneStrobeMesh: GpuMesh? = null

    // Player car cached mesh key
    private var playerGeoKey: String = ""
    private var playerGeo: CarMeshFactory.CarGeometry? = null

    // Traffic car mesh cache keyed by "presetIdx_hex"
    private val trafficCache = HashMap<String, CarMeshFactory.CarGeometry>()

    // Showroom interactive rotation state
    @Volatile var showroomYawDeg: Float = 28f
    @Volatile var showroomAutoRotate: Boolean = true
    @Volatile var cameraMode: CameraMode = CameraMode.CHASE
    @Volatile var showroomCarKey: String = "pride_131|white|stock|0.2"
    @Volatile var showroomEnv: IranEnvironment = IranEnvironment.TEHRAN_HEMMAT

    private var lastFrameNs = System.nanoTime()
    private var screenAspect = 1f

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.043f, 0.071f, 0.114f, 1.0f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)

        litShader = ShaderProgram(ShaderProgram.LIT_VERTEX_SHADER, ShaderProgram.LIT_FRAGMENT_SHADER)
        uVp = litShader.uniform("uVpMatrix")
        uModel = litShader.uniform("uModelMatrix")
        uNormal = litShader.uniform("uNormalMatrix")
        uHillEnabled = litShader.uniform("uHillEnabled")
        uHillA1 = litShader.uniform("uHillA1")
        uHillF1 = litShader.uniform("uHillF1")
        uHillP1 = litShader.uniform("uHillP1")
        uHillA2 = litShader.uniform("uHillA2")
        uHillF2 = litShader.uniform("uHillF2")
        uHillP2 = litShader.uniform("uHillP2")
        uSunDir = litShader.uniform("uSunDir")
        uSunColor = litShader.uniform("uSunColor")
        uSkyColor = litShader.uniform("uSkyColor")
        uGroundBounce = litShader.uniform("uGroundBounce")
        uFogColor = litShader.uniform("uFogColor")
        uCameraPos = litShader.uniform("uCameraPos")
        uFogDensity = litShader.uniform("uFogDensity")
        uSunIntensity = litShader.uniform("uSunIntensity")
        uAmbientIntensity = litShader.uniform("uAmbientIntensity")
        uSpecularStrength = litShader.uniform("uSpecularStrength")
        aPos = litShader.attrib("aPosition")
        aNormal = litShader.attrib("aNormal")
        aColor = litShader.attrib("aColor")
        aEmissive = litShader.attrib("aEmissive")

        skyShader = ShaderProgram(ShaderProgram.SKY_VERTEX_SHADER, ShaderProgram.SKY_FRAGMENT_SHADER)
        skyPos = skyShader.attrib("aPos")
        skyTop = skyShader.uniform("uTopColor")
        skyHorizon = skyShader.uniform("uHorizonColor")
        skySun = skyShader.uniform("uSunColor")
        skySunPos = skyShader.uniform("uSunPos")
        skyHorizonY = skyShader.uniform("uHorizonY")
        skyAspect = skyShader.uniform("uAspect")
        skyTime = skyShader.uniform("uTime")
        skyStars = skyShader.uniform("uStarAmount")

        // Reset lazily initialized sign & shadow shaders so showroom startup stays instant
        texShader = null
        shadowShader = null
        signTextures?.release()
        signTextures = null
        shadowQuadBuf = null
        pedestrianMeshes = null

        val quadVerts = floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f)
        skyQuad = ByteBuffer.allocateDirect(quadVerts.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply {
                put(quadVerts)
                position(0)
            }

        loadedEnv = null
        roadMesh = null
        propMeshes = null
        mountainSnowMesh = null
        mountainGreenMesh = null
        mountainDesertMesh = null
        miladMesh = null
        gantryMesh = null
        coinMesh = null
        nitroCanMesh = null
        turntableMesh = null
        homePlazaMesh = null
        heroDriverParts = null
        flameMesh = null
        potholeMesh = null
        roadworkMesh = null
        crosswalkMesh = null
        birdBodyMesh = null
        birdWingLeftMesh = null
        birdWingRightMesh = null
        airplaneBodyMesh = null
        airplaneStrobeMesh = null
        playerGeoKey = ""
        trafficCache.clear()
        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        screenAspect = if (height > 0) width.toFloat() / height.toFloat() else 1f
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNs = now

        when (sceneMode) {
            RenderSceneMode.RACE -> {
                sim.step(dt)
                renderRaceScene()
            }
            RenderSceneMode.HOME_SCENIC -> {
                sim.worldTime += dt
                renderHomeScenicScene()
            }
            RenderSceneMode.SHOWROOM -> {
                if (showroomAutoRotate) {
                    showroomYawDeg = (showroomYawDeg + dt * 22f) % 360f
                }
                renderShowroomScene()
            }
        }
    }

    private fun ensureEnvLoaded(env: IranEnvironment) {
        if (loadedEnv == env && roadMesh != null && propMeshes != null) return
        loadedEnv = env
        roadMesh = WorldMeshFactory.buildRoadSegment(env)
        propMeshes = (0 until WorldMeshFactory.PROP_VARIANTS).map { variant ->
            WorldMeshFactory.buildSidePropBlock(env, variant)
        }
    }

    private fun getMilad(): GpuMesh = miladMesh ?: WorldMeshFactory.buildMiladTower().also { miladMesh = it }
    private fun getMountainSnow(): GpuMesh = mountainSnowMesh ?: WorldMeshFactory.buildMountainPeak(snowy = true, desertDune = false).also { mountainSnowMesh = it }
    private fun getMountainGreen(): GpuMesh = mountainGreenMesh ?: WorldMeshFactory.buildMountainPeak(snowy = false, desertDune = false).also { mountainGreenMesh = it }
    private fun getMountainDesert(): GpuMesh = mountainDesertMesh ?: WorldMeshFactory.buildMountainPeak(snowy = false, desertDune = true).also { mountainDesertMesh = it }
    private fun getGantry(): GpuMesh = gantryMesh ?: WorldMeshFactory.buildHighwayGantry().also { gantryMesh = it }
    private fun getCoin(): GpuMesh = coinMesh ?: WorldMeshFactory.buildCoin().also { coinMesh = it }
    private fun getNitroCan(): GpuMesh = nitroCanMesh ?: WorldMeshFactory.buildNitroCan().also { nitroCanMesh = it }
    private fun getTurntable(): GpuMesh = turntableMesh ?: WorldMeshFactory.buildTurntable().also { turntableMesh = it }
    private fun getHomePlaza(): GpuMesh = homePlazaMesh ?: WorldMeshFactory.buildHomePlaza().also { homePlazaMesh = it }
    private fun getHeroDriver(): PedestrianMeshFactory.PedestrianParts = heroDriverParts ?: PedestrianMeshFactory.buildHeroDriver().also { heroDriverParts = it }
    private fun getFlame(): GpuMesh = flameMesh ?: WorldMeshFactory.buildNitroFlame().also { flameMesh = it }
    private fun getPothole(): GpuMesh = potholeMesh ?: WorldMeshFactory.buildPotholeMesh().also { potholeMesh = it }
    private fun getRoadwork(): GpuMesh = roadworkMesh ?: WorldMeshFactory.buildRoadworkBarricadeMesh().also { roadworkMesh = it }
    private fun getCrosswalk(): GpuMesh = crosswalkMesh ?: WorldMeshFactory.buildCrosswalkMesh().also { crosswalkMesh = it }
    private fun getBirdBody(): GpuMesh = birdBodyMesh ?: WorldMeshFactory.buildBirdBody().also { birdBodyMesh = it }
    private fun getBirdWingLeft(): GpuMesh = birdWingLeftMesh ?: WorldMeshFactory.buildBirdWing(isRight = false).also { birdWingLeftMesh = it }
    private fun getBirdWingRight(): GpuMesh = birdWingRightMesh ?: WorldMeshFactory.buildBirdWing(isRight = true).also { birdWingRightMesh = it }
    private fun getAirplaneBody(): GpuMesh = airplaneBodyMesh ?: WorldMeshFactory.buildAirplaneBody().also { airplaneBodyMesh = it }
    private fun getAirplaneStrobe(): GpuMesh = airplaneStrobeMesh ?: WorldMeshFactory.buildAirplaneStrobe().also { airplaneStrobeMesh = it }
    private fun getPedestrians(): List<PedestrianMeshFactory.PedestrianParts> =
        pedestrianMeshes ?: PedestrianMeshFactory.outfits.map { PedestrianMeshFactory.buildPedestrian(it) }
            .also { pedestrianMeshes = it }

    private fun getOrBuildPlayerGeo(): CarMeshFactory.CarGeometry {
        val key = if (sceneMode != RenderSceneMode.RACE) {
            showroomCarKey
        } else {
            val st = sim.playerCarState
            "${sim.playerSpec.id}|${st.paintId}|${st.rimId}|${st.rideHeightLower}"
        }
        val cached = playerGeo
        if (cached != null && key == playerGeoKey) return cached
        val parts = key.split("|")
        val spec = CarCatalog.carById(parts.getOrNull(0) ?: "pride_131")
        val paint = CarCatalog.paintById(parts.getOrNull(1) ?: spec.defaultPaintId)
        val rim = CarCatalog.rimById(parts.getOrNull(2) ?: "stock")
        val lower = parts.getOrNull(3)?.toFloatOrNull() ?: 0.2f
        val built = CarMeshFactory.buildCar(spec, paint, rim, lower, isPlayer = true)
        playerGeo = built
        playerGeoKey = key
        return built
    }

    private fun getOrBuildTrafficGeo(presetIdx: Int, paintHex: Long): CarMeshFactory.CarGeometry {
        val key = "${presetIdx}_$paintHex"
        trafficCache[key]?.let { return it }
        val preset = GameSimulation.TRAFFIC_PRESETS[presetIdx]
        val spec = CarCatalog.cars.first().copy(
            bodyType = preset.bodyType,
            width = preset.width,
            length = preset.length,
            height = preset.height,
        )
        val paint = com.example.data.CarPaint("t", "", paintHex, 0, 0.3f)
        val rim = CarCatalog.rims.first()
        val geo = CarMeshFactory.buildCar(spec, paint, rim, 0f, isPlayer = false)
        trafficCache[key] = geo
        return geo
    }

    private data class SkyMood(
        val topHex: Long,
        val horizonHex: Long,
        val fogHex: Long,
        val sunR: Float,
        val sunG: Float,
        val sunB: Float,
        val sunX: Float,
        val sunY: Float,
        val sunDirX: Float,
        val sunDirY: Float,
        val sunDirZ: Float,
        val sunIntensity: Float,
        val ambientIntensity: Float,
        val starAmount: Float,
    )

    private fun moodsFor(env: IranEnvironment): List<SkyMood> = when (env) {
        IranEnvironment.TEHRAN_HEMMAT -> listOf(
            SkyMood(0xFF1A2852, 0xFFF28B4E, 0xFFD9875D, 1.0f, 0.80f, 0.48f, 0.72f, 0.64f, 0.55f, 0.48f, -0.68f, 1.05f, 0.58f, 0.05f),
            SkyMood(0xFF1E173B, 0xFFE5685A, 0xFFAC6568, 1.0f, 0.62f, 0.44f, 0.62f, 0.58f, 0.42f, 0.34f, -0.84f, 0.86f, 0.50f, 0.45f),
            SkyMood(0xFF1B5BA6, 0xFFB8E2FF, 0xFF9AC5E6, 1.0f, 0.96f, 0.86f, 0.34f, 0.80f, -0.35f, 0.82f, -0.45f, 1.16f, 0.68f, 0.0f),
            SkyMood(0xFF2B2C5C, 0xFFF2A47E, 0xFFD19378, 1.0f, 0.82f, 0.60f, 0.56f, 0.68f, 0.25f, 0.56f, -0.78f, 0.98f, 0.60f, 0.12f),
        )
        IranEnvironment.CHALUS_ROAD -> listOf(
            SkyMood(0xFF1F74C9, 0xFFC5E8FF, 0xFF9AC9EB, 1.0f, 0.96f, 0.85f, 0.28f, 0.80f, -0.40f, 0.85f, -0.35f, 1.15f, 0.66f, 0.0f),
            SkyMood(0xFF2B548E, 0xFFF2BA88, 0xFFC8A690, 1.0f, 0.84f, 0.58f, 0.64f, 0.68f, 0.45f, 0.52f, -0.72f, 1.05f, 0.60f, 0.06f),
            SkyMood(0xFF1F2B52, 0xFFD98BA0, 0xFF9C7B96, 1.0f, 0.72f, 0.60f, 0.50f, 0.60f, 0.10f, 0.38f, -0.92f, 0.82f, 0.52f, 0.42f),
            SkyMood(0xFF2E85B8, 0xFFDDF3FF, 0xFFAACFE8, 1.0f, 0.97f, 0.90f, 0.40f, 0.78f, -0.22f, 0.80f, -0.56f, 1.12f, 0.68f, 0.0f),
        )
        IranEnvironment.MARANJAB_DESERT -> listOf(
            SkyMood(0xFF3E204E, 0xFFFF9B3E, 0xFFE58C48, 1.0f, 0.78f, 0.42f, 0.50f, 0.64f, 0.25f, 0.38f, -0.89f, 1.12f, 0.56f, 0.18f),
            SkyMood(0xFF12183A, 0xFF7B4C74, 0xFF5D4660, 0.96f, 0.78f, 0.88f, 0.32f, 0.74f, -0.30f, 0.55f, -0.78f, 0.62f, 0.48f, 0.95f),
            SkyMood(0xFF246BB5, 0xFFFFDFB0, 0xFFE2BE92, 1.0f, 0.94f, 0.76f, 0.66f, 0.78f, 0.42f, 0.76f, -0.49f, 1.18f, 0.64f, 0.0f),
            SkyMood(0xFF6B233C, 0xFFFF7A36, 0xFFD97240, 1.0f, 0.60f, 0.32f, 0.48f, 0.59f, 0.18f, 0.30f, -0.94f, 1.02f, 0.54f, 0.32f),
        )
    }

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    private fun lerpColor(hexA: Long, hexB: Long, t: Float): Triple<Float, Float, Float> {
        val (ar, ag, ab) = hexToRgb(hexA)
        val (br, bg, bb) = hexToRgb(hexB)
        return Triple(lerp(ar, br, t), lerp(ag, bg, t), lerp(ab, bb, t))
    }

    private fun sampleMood(env: IranEnvironment, timeSec: Float): ActiveMood {
        val list = moodsFor(env)
        val cycleSec = 32f
        val pos = (timeSec / cycleSec) % list.size
        val idxA = pos.toInt() % list.size
        val idxB = (idxA + 1) % list.size
        val rawT = pos - idxA
        // Hold each sky mood gracefully, then crossfade smoothly over the final 35% of the cycle
        val fadeT = ((rawT - 0.65f) / 0.35f).coerceIn(0f, 1f)
        val t = fadeT * fadeT * (3f - 2f * fadeT)
        val a = list[idxA]
        val b = list[idxB]
        return ActiveMood(
            topRgb = lerpColor(a.topHex, b.topHex, t),
            horizonRgb = lerpColor(a.horizonHex, b.horizonHex, t),
            fogRgb = lerpColor(a.fogHex, b.fogHex, t),
            sunR = lerp(a.sunR, b.sunR, t),
            sunG = lerp(a.sunG, b.sunG, t),
            sunB = lerp(a.sunB, b.sunB, t),
            sunX = lerp(a.sunX, b.sunX, t),
            sunY = lerp(a.sunY, b.sunY, t),
            sunDirX = lerp(a.sunDirX, b.sunDirX, t),
            sunDirY = lerp(a.sunDirY, b.sunDirY, t),
            sunDirZ = lerp(a.sunDirZ, b.sunDirZ, t),
            sunIntensity = lerp(a.sunIntensity, b.sunIntensity, t),
            ambientIntensity = lerp(a.ambientIntensity, b.ambientIntensity, t),
            starAmount = lerp(a.starAmount, b.starAmount, t),
        )
    }

    private data class ActiveMood(
        val topRgb: Triple<Float, Float, Float>,
        val horizonRgb: Triple<Float, Float, Float>,
        val fogRgb: Triple<Float, Float, Float>,
        val sunR: Float, val sunG: Float, val sunB: Float,
        val sunX: Float, val sunY: Float,
        val sunDirX: Float, val sunDirY: Float, val sunDirZ: Float,
        val sunIntensity: Float, val ambientIntensity: Float,
        val starAmount: Float,
    )

    private fun drawSky(mood: ActiveMood, horizonY: Float) {
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        skyShader.use()
        GLES20.glUniform3f(skyTop, mood.topRgb.first, mood.topRgb.second, mood.topRgb.third)
        GLES20.glUniform3f(skyHorizon, mood.horizonRgb.first, mood.horizonRgb.second, mood.horizonRgb.third)
        GLES20.glUniform3f(skySun, mood.sunR, mood.sunG, mood.sunB)
        GLES20.glUniform2f(skySunPos, mood.sunX, mood.sunY)
        GLES20.glUniform1f(skyHorizonY, horizonY)
        GLES20.glUniform1f(skyAspect, screenAspect)
        GLES20.glUniform1f(skyTime, sim.worldTime)
        GLES20.glUniform1f(skyStars, mood.starAmount)
        skyQuad.position(0)
        GLES20.glVertexAttribPointer(skyPos, 2, GLES20.GL_FLOAT, false, 0, skyQuad)
        GLES20.glEnableVertexAttribArray(skyPos)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
    }

    private fun applyLitUniforms(
        env: IranEnvironment,
        mood: ActiveMood,
        camX: Float, camY: Float, camZ: Float,
        fogDensity: Float,
        specular: Float,
    ) {
        litShader.use()
        val (gr, gg, gb) = hexToRgb(env.groundHex)
        GLES20.glUniform3f(uSunDir, mood.sunDirX, mood.sunDirY, mood.sunDirZ)
        GLES20.glUniform3f(uSunColor, mood.sunR, mood.sunG, mood.sunB)
        GLES20.glUniform3f(uSkyColor, mood.horizonRgb.first * 0.70f + 0.22f, mood.horizonRgb.second * 0.70f + 0.22f, mood.horizonRgb.third * 0.72f + 0.28f)
        GLES20.glUniform3f(uGroundBounce, gr * 0.55f + 0.08f, gg * 0.55f + 0.08f, gb * 0.55f + 0.08f)
        GLES20.glUniform3f(uFogColor, mood.fogRgb.first, mood.fogRgb.second, mood.fogRgb.third)
        GLES20.glUniform3f(uCameraPos, camX, camY, camZ)
        GLES20.glUniform1f(uFogDensity, fogDensity)
        GLES20.glUniform1f(uSunIntensity, mood.sunIntensity)
        GLES20.glUniform1f(uAmbientIntensity, mood.ambientIntensity)
        GLES20.glUniform1f(uSpecularStrength, specular)
    }

    private fun setLitHillUniforms(enabled: Boolean, env: IranEnvironment, distExact: Double) {
        if (!enabled) {
            GLES20.glUniform1f(uHillEnabled, 0f)
            return
        }
        val p = RoadProfile.paramsFor(env)
        val (p1, p2) = RoadProfile.phaseAngles(distExact, env)
        GLES20.glUniform1f(uHillEnabled, 1f)
        GLES20.glUniform1f(uHillA1, p.a1)
        GLES20.glUniform1f(uHillF1, p.f1)
        GLES20.glUniform1f(uHillP1, p1)
        GLES20.glUniform1f(uHillA2, p.a2)
        GLES20.glUniform1f(uHillF2, p.f2)
        GLES20.glUniform1f(uHillP2, p2)
    }

    private fun setShadowHillUniforms(enabled: Boolean, env: IranEnvironment, distExact: Double) {
        if (!enabled) {
            GLES20.glUniform1f(sHillEnabled, 0f)
            return
        }
        val p = RoadProfile.paramsFor(env)
        val (p1, p2) = RoadProfile.phaseAngles(distExact, env)
        GLES20.glUniform1f(sHillEnabled, 1f)
        GLES20.glUniform1f(sHillA1, p.a1)
        GLES20.glUniform1f(sHillF1, p.f1)
        GLES20.glUniform1f(sHillP1, p1)
        GLES20.glUniform1f(sHillA2, p.a2)
        GLES20.glUniform1f(sHillF2, p.f2)
        GLES20.glUniform1f(sHillP2, p2)
    }

    private fun renderRaceScene() {
        val env = sim.env
        ensureEnvLoaded(env)
        val mood = sampleMood(env, sim.worldTime)
        val distExact = sim.distanceMetersExact
        val pitchRad = sim.playerPitchRad
        val bounceY = sim.playerBounceY

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        // Shift sky horizon smoothly with road slope so uphill/downhill grades feel vivid!
        val skyHorizon = (0.54f - pitchRad * 0.90f).coerceIn(0.36f, 0.72f)
        drawSky(mood = mood, horizonY = skyHorizon)

        val shake = sim.cameraShake
        val sx = if (shake > 0.001f) sin(sim.worldTime * 48f) * shake else 0f
        val sy = if (shake > 0.001f) cos(sim.worldTime * 61f) * shake * 0.6f else 0f

        val baseFov = if (screenAspect < 0.75f) 66f else 56f
        val fov = baseFov + (if (sim.nitroActive) 11f else 0f) + (sim.playerSpeedMs / 75f) * 6f
        Matrix.perspectiveM(projMatrix, 0, fov, screenAspect, 0.4f, 360f)

        val camX: Float; val camY: Float; val camZ: Float
        val lookX: Float; val lookY: Float; val lookZ: Float
        when (cameraMode) {
            CameraMode.CHASE -> {
                camZ = 7.4f
                lookZ = -18f
                val camRoadY = RoadProfile.relElevation(distExact, camZ, env)
                val lookRoadY = RoadProfile.relElevation(distExact, lookZ, env)
                camX = sim.playerX * 0.82f + sx
                camY = camRoadY + 3.25f + bounceY * 0.35f + sy
                lookX = sim.playerX * 0.88f
                lookY = 1.05f + lookRoadY * 0.65f + bounceY * 0.25f
            }
            CameraMode.SPORT -> {
                camZ = 5.4f
                lookZ = -22f
                val camRoadY = RoadProfile.relElevation(distExact, camZ, env)
                val lookRoadY = RoadProfile.relElevation(distExact, lookZ, env)
                camX = sim.playerX * 0.90f + sx
                camY = camRoadY + 2.15f + bounceY * 0.45f + sy
                lookX = sim.playerX * 0.94f
                lookY = 0.95f + lookRoadY * 0.68f + bounceY * 0.25f
            }
            CameraMode.HOOD -> {
                camZ = -0.35f
                lookZ = -32f
                val camRoadY = RoadProfile.relElevation(distExact, camZ, env)
                val lookRoadY = RoadProfile.relElevation(distExact, lookZ, env)
                camX = sim.playerX + sx * 0.5f
                camY = camRoadY + 1.24f + bounceY * 0.75f + sy * 0.5f
                lookX = sim.playerX - sim.playerYaw * 12f
                lookY = 0.95f + lookRoadY * 0.72f + bounceY * 0.5f
            }
        }

        Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, lookX, lookY, lookZ, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        applyLitUniforms(env, mood, camX, camY, camZ, fogDensity = 0.0052f, specular = 0.24f)
        GLES20.glUniformMatrix4fv(uVp, 1, false, vpMatrix, 0)

        // Distant Iranian Horizon Landmarks (keep flat behind rolling hills)
        setLitHillUniforms(enabled = false, env, distExact)
        val horizonBase = (RoadProfile.relElevation(distExact, -180f, env) * 0.20f) - 4f
        when (env) {
            IranEnvironment.TEHRAN_HEMMAT -> {
                drawMesh(getMilad(), 56f, horizonBase, -210f, 0f, 0f, 0f, 0.92f)
                drawMesh(getMountainSnow(), -70f, horizonBase - 2f, -245f, 0f, 18f, 0f, 1.35f)
                drawMesh(getMountainSnow(), 20f, horizonBase - 4f, -255f, 0f, 45f, 0f, 1.1f)
                drawMesh(getMountainSnow(), 115f, horizonBase - 2f, -238f, 0f, -22f, 0f, 1.25f)
            }
            IranEnvironment.CHALUS_ROAD -> {
                drawMesh(getMountainGreen(), -78f, horizonBase - 2f, -220f, 0f, 25f, 0f, 1.55f)
                drawMesh(getMountainGreen(), 72f, horizonBase - 2f, -235f, 0f, -15f, 0f, 1.45f)
                drawMesh(getMountainSnow(), -5f, horizonBase - 6f, -270f, 0f, 12f, 0f, 1.35f)
            }
            IranEnvironment.MARANJAB_DESERT -> {
                drawMesh(getMountainDesert(), -68f, horizonBase, -210f, 0f, 10f, 0f, 1.5f)
                drawMesh(getMountainDesert(), 68f, horizonBase, -225f, 0f, -20f, 0f, 1.6f)
            }
        }

        // Ambient flying birds (V-formation with flapping wings) & commercial airliners across the sky
        drawSkyObjectsPass(env, mood, camX, camY, camZ)
        applyLitUniforms(env, mood, camX, camY, camZ, fogDensity = 0.0052f, specular = 0.24f)
        GLES20.glUniformMatrix4fv(uVp, 1, false, vpMatrix, 0)

        // Repeating road & 4 diverse building segments bent smoothly along RoadProfile via GPU shader
        val segLenD = WorldMeshFactory.SEGMENT_LEN.toDouble()
        val baseSegIdx = floor(distExact / segLenD).toLong()
        val rMesh = roadMesh
        val pMeshes = propMeshes
        val peds = WorldMeshFactory.pedestrianPlacements(env)
        setLitHillUniforms(enabled = true, env, distExact)
        for (i in -2..6) {
            val worldSegId = baseSegIdx + i
            val z = (distExact - worldSegId.toDouble() * segLenD).toFloat()
            if (rMesh != null) drawMesh(rMesh, 0f, 0f, z, 0f, 0f, 0f, 1f)
            if (pMeshes != null && pMeshes.isNotEmpty()) {
                val variant = WorldMeshFactory.segVariant(worldSegId.toInt())
                drawMesh(pMeshes[variant], 0f, 0f, z, 0f, 0f, 0f, 1f)
            }
        }

        // Rigid overhead gantries & walking sidewalk pedestrians aligned to exact hill height
        setLitHillUniforms(enabled = false, env, distExact)
        for (i in -2..6) {
            val worldSegId = baseSegIdx + i
            val z = (distExact - worldSegId.toDouble() * segLenD).toFloat()
            if (isGantrySegment(env, worldSegId)) {
                val gy = RoadProfile.relElevation(distExact, z, env)
                drawMesh(getGantry(), 0f, gy, z, 0f, 0f, 0f, 1f)
            }
            if (peds.isNotEmpty() && i in -1..3) {
                val pedList = getPedestrians()
                for (ped in peds) {
                    val walkCycle = sim.worldTime * ped.speed * 5.2f + ped.phase
                    val walkDrift = ((sim.worldTime * ped.speed * 0.85f + ped.phase * 2.1f) % 10f) - 5f
                    val pz = z + ped.z + walkDrift * ped.dirSign
                    if (pz < -135f || pz > 16f) continue
                    val swingDeg = sin(walkCycle) * 28f
                    val bobY = kotlin.math.abs(sin(walkCycle)) * 0.045f
                    val yaw = if (ped.dirSign > 0f) 0f else 180f
                    val py = RoadProfile.relElevation(distExact, pz, env) + 0.21f + bobY
                    drawPedestrian(pedList[ped.outfitIndex % pedList.size], ped.x, py, pz, yaw, swingDeg)
                }
            }
        }

        // Flat ground-hugging hazard decals (potholes & crosswalk zebra stripes) curved via vertex shader
        setLitHillUniforms(enabled = true, env, distExact)
        GLES20.glEnable(GLES20.GL_POLYGON_OFFSET_FILL)
        GLES20.glPolygonOffset(-2f, -2f)
        synchronized(sim.hazards) {
            for (h in sim.hazards) {
                if (h.z < -200f || h.z > 18f) continue
                when (h.type) {
                    HazardType.POTHOLE -> drawMesh(getPothole(), h.x, 0f, h.z, 0f, (h.id * 47f) % 360f, 0f, 1f)
                    HazardType.CROSSING_PEDESTRIAN -> drawMesh(getCrosswalk(), 0f, 0f, h.z, 0f, 0f, 0f, 1f)
                    HazardType.ROADWORK_SIGN -> Unit
                }
            }
        }
        GLES20.glDisable(GLES20.GL_POLYGON_OFFSET_FILL)

        // Rigid roadwork barricades & crossing pedestrians aligned to hill elevation & slope
        setLitHillUniforms(enabled = false, env, distExact)
        val pedList = getPedestrians()
        synchronized(sim.hazards) {
            for (h in sim.hazards) {
                if (h.z < -200f || h.z > 18f) continue
                val hy = RoadProfile.relElevation(distExact, h.z, env)
                when (h.type) {
                    HazardType.ROADWORK_SIGN -> {
                        val hPitch = RoadProfile.pitchDegAt(distExact, h.z, env)
                        drawMesh(getRoadwork(), h.x, hy, h.z, hPitch, 0f, 0f, 1f)
                    }
                    HazardType.CROSSING_PEDESTRIAN -> {
                        val swingDeg = sin(h.walkPhase) * 32f
                        val bobY = kotlin.math.abs(sin(h.walkPhase)) * 0.055f
                        val yaw = if (h.dirSign > 0f) 90f else -90f
                        drawPedestrian(pedList[h.outfitIndex % pedList.size], h.x, hy + bobY, h.z, yaw, swingDeg)
                    }
                    HazardType.POTHOLE -> Unit
                }
            }
        }

        // Collectible coins & nitro cans hovering along curved road elevation
        val spinAngle = (sim.worldTime * 165f) % 360f
        synchronized(sim.pickups) {
            for (p in sim.pickups) {
                if (p.collected || p.z < -190f || p.z > 14f) continue
                val bob = sin(sim.worldTime * 4f + p.id) * 0.16f
                val py = RoadProfile.relElevation(distExact, p.z, env)
                if (p.isNitro) {
                    drawMesh(getNitroCan(), p.x, py + 1.05f + bob, p.z, 0f, spinAngle, 12f, 1.05f)
                } else {
                    drawMesh(getCoin(), p.x, py + 0.92f + bob, p.z, 0f, spinAngle, 0f, 1f)
                }
            }
        }

        // Pure dark fog-immune contact shadows conforming to curved hills/valleys beneath cars, hazards & pedestrians!
        val shShader = ensureShadowShader()
        if (shShader != null) {
            drawRaceShadowsPass(env, distExact, segLenD, baseSegIdx, peds, mood, camX, camY, camZ, shShader)
        }

        // Restore litShader for cars (glossy dual-band clearcoat reflections, rigid pitch along road slope!)
        applyLitUniforms(env, mood, camX, camY, camZ, fogDensity = 0.0052f, specular = 1.15f)
        GLES20.glUniformMatrix4fv(uVp, 1, false, vpMatrix, 0)
        setLitHillUniforms(enabled = false, env, distExact)
        synchronized(sim.traffic) {
            for (car in sim.traffic) {
                if (car.z < -200f || car.z > 22f) continue
                val geo = getOrBuildTrafficGeo(car.specIndex, car.paintHex)
                val yaw = if (car.speed < 0f) 180f else 0f
                val cy = RoadProfile.relElevation(distExact, car.z, env)
                val cPitch = RoadProfile.pitchDegAt(distExact, car.z, env)
                drawCar(geo, car.x, cy, car.z, yaw, 0f, cPitch, car.wheelAngle, braking = false, nitroFlame = false)
            }
        }

        // Player car (maximum studio-grade metallic clearcoat reflections + uphill/downhill pitch + suspension hop!)
        if (cameraMode != CameraMode.HOOD) {
            GLES20.glUniform1f(uSpecularStrength, 1.48f)
            val pGeo = getOrBuildPlayerGeo()
            val yawDeg = Math.toDegrees(sim.playerYaw.toDouble()).toFloat()
            val rollDeg = Math.toDegrees(sim.playerRoll.toDouble()).toFloat()
            val pitchDeg = Math.toDegrees(sim.playerPitchRad.toDouble()).toFloat()
            drawCar(
                geo = pGeo,
                x = sim.playerX,
                y = bounceY,
                z = 0f,
                yawDeg = yawDeg,
                rollDeg = rollDeg,
                pitchDeg = pitchDeg,
                wheelSpinRad = sim.wheelSpin,
                braking = sim.brakePressed,
                nitroFlame = sim.nitroActive,
            )
        }

        // Textured crisp Persian road signs, shopfronts, bus stops, roadwork warnings & creator billboards
        val (shader, bank) = ensureSignRenderer()
        if (shader != null && bank != null) {
            drawPersianSignsPass(env, mood, camX, camY, camZ, segLenD, distExact, baseSegIdx, shader, bank)
        }
    }

    private fun isGantrySegment(env: IranEnvironment, worldSegId: Long): Boolean {
        return env != IranEnvironment.MARANJAB_DESERT && worldSegId >= 4L && ((worldSegId - 4L) % 6L == 0L)
    }

    private fun ensureTexShaderOnly(): ShaderProgram? {
        return texShader ?: ShaderProgram(ShaderProgram.TEX_VERTEX_SHADER, ShaderProgram.TEX_FRAGMENT_SHADER).also {
            tMvp = it.uniform("uMvpMatrix")
            tModel = it.uniform("uModelMatrix")
            tTex = it.uniform("uTexture")
            tFogColor = it.uniform("uFogColor")
            tCamPos = it.uniform("uCameraPos")
            tFogDensity = it.uniform("uFogDensity")
            tEmissive = it.uniform("uEmissiveBoost")
            tPos = it.attrib("aPosition")
            tUv = it.attrib("aTexCoord")
            texShader = it
        }
    }

    private fun ensureShadowShader(): ShaderProgram? {
        if (shadowQuadBuf == null) {
            val verts = floatArrayOf(
                -0.5f, 0f,  0.5f,
                 0.5f, 0f,  0.5f,
                 0.5f, 0f, -0.5f,
                -0.5f, 0f,  0.5f,
                 0.5f, 0f, -0.5f,
                -0.5f, 0f, -0.5f,
            )
            shadowQuadBuf = ByteBuffer.allocateDirect(verts.size * 4)
                .order(ByteOrder.nativeOrder())
                .asFloatBuffer()
                .apply {
                    put(verts)
                    position(0)
                }
        }
        return shadowShader ?: ShaderProgram(ShaderProgram.SHADOW_VERTEX_SHADER, ShaderProgram.SHADOW_FRAGMENT_SHADER).also {
            sVp = it.uniform("uVpMatrix")
            sModel = it.uniform("uModelMatrix")
            sCamPos = it.uniform("uCameraPos")
            sStrength = it.uniform("uStrength")
            sHillEnabled = it.uniform("uHillEnabled")
            sHillA1 = it.uniform("uHillA1")
            sHillF1 = it.uniform("uHillF1")
            sHillP1 = it.uniform("uHillP1")
            sHillA2 = it.uniform("uHillA2")
            sHillF2 = it.uniform("uHillF2")
            sHillP2 = it.uniform("uHillP2")
            sPos = it.attrib("aPosition")
            shadowShader = it
        }
    }

    private fun ensureSignRenderer(): Pair<ShaderProgram?, PersianSignRenderer.TextureBank?> {
        val ctx = context ?: return null to null
        val sh = ensureTexShaderOnly()
        val bank = signTextures ?: PersianSignRenderer.TextureBank(ctx.applicationContext).also {
            signTextures = it
        }
        return sh to bank
    }

    private fun renderShowroomScene() {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        val showroomMood = sampleMood(IranEnvironment.TEHRAN_HEMMAT, 0f)
        drawSky(mood = showroomMood, horizonY = 0.48f)

        val fov = if (screenAspect < 0.75f) 46f else 38f
        Matrix.perspectiveM(projMatrix, 0, fov, screenAspect, 0.5f, 120f)
        val camDist = if (screenAspect < 0.75f) 8.4f else 6.6f
        val camX = 0f
        val camY = 1.88f
        val camZ = camDist
        Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, 0f, 0.76f, 0f, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        applyLitUniforms(
            env = IranEnvironment.TEHRAN_HEMMAT,
            mood = showroomMood,
            camX = camX,
            camY = camY,
            camZ = camZ,
            fogDensity = 0.0045f,
            specular = 0.90f,
        )
        GLES20.glUniformMatrix4fv(uVp, 1, false, vpMatrix, 0)
        setLitHillUniforms(enabled = false, IranEnvironment.TEHRAN_HEMMAT, 0.0)
        // Front-3/4 studio key light so paint, headlights, and alloy wheels pop cleanly
        GLES20.glUniform3f(uSunDir, 0.48f, 0.60f, 0.64f)
        GLES20.glUniform3f(uSunColor, 1.0f, 0.95f, 0.86f)
        GLES20.glUniform1f(uSunIntensity, 1.15f)
        GLES20.glUniform1f(uAmbientIntensity, 0.72f)

        // Subtle Milad Tower in showroom sunset backdrop
        drawMesh(getMilad(), -28f, -12f, -92f, 0f, 0f, 0f, 0.45f)

        // Circular turntable platform
        drawMesh(getTurntable(), 0f, 0f, 0f, 0f, showroomYawDeg, 0f, 1f)

        // Soft grounded pure-dark contact shadow underneath showroom car
        val sh = ensureShadowShader()
        val qBuf = shadowQuadBuf
        if (sh != null && qBuf != null) {
            GLES20.glEnable(GLES20.GL_BLEND)
            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
            GLES20.glEnable(GLES20.GL_POLYGON_OFFSET_FILL)
            GLES20.glPolygonOffset(-3f, -3f)
            GLES20.glDepthMask(false)
            sh.use()
            GLES20.glUniformMatrix4fv(sVp, 1, false, vpMatrix, 0)
            setShadowHillUniforms(enabled = false, IranEnvironment.TEHRAN_HEMMAT, 0.0)
            GLES20.glUniform3f(sCamPos, camX, camY, camZ)
            GLES20.glUniform1f(sStrength, 0.92f)
            qBuf.position(0)
            GLES20.glVertexAttribPointer(sPos, 3, GLES20.GL_FLOAT, false, 0, qBuf)
            GLES20.glEnableVertexAttribArray(sPos)
            drawShadowOval(0f, 0.015f, 0f, showroomYawDeg, 2.55f, 5.15f)
            GLES20.glDepthMask(true)
            GLES20.glDisable(GLES20.GL_POLYGON_OFFSET_FILL)
            GLES20.glDisable(GLES20.GL_BLEND)
        }

        // Player car spinning on turntable with showroom dual-band clearcoat reflections
        applyLitUniforms(
            env = IranEnvironment.TEHRAN_HEMMAT,
            mood = showroomMood,
            camX = camX,
            camY = camY,
            camZ = camZ,
            fogDensity = 0.0045f,
            specular = 1.55f,
        )
        GLES20.glUniformMatrix4fv(uVp, 1, false, vpMatrix, 0)
        setLitHillUniforms(enabled = false, IranEnvironment.TEHRAN_HEMMAT, 0.0)
        GLES20.glUniform3f(uSunDir, 0.48f, 0.60f, 0.64f)
        GLES20.glUniform3f(uSunColor, 1.0f, 0.95f, 0.86f)
        GLES20.glUniform1f(uSunIntensity, 1.15f)
        GLES20.glUniform1f(uAmbientIntensity, 0.72f)
        val geo = getOrBuildPlayerGeo()
        drawCar(
            geo = geo,
            x = 0f,
            y = 0f,
            z = 0f,
            yawDeg = showroomYawDeg,
            rollDeg = 0f,
            pitchDeg = 0f,
            wheelSpinRad = 0f,
            braking = false,
            nitroFlame = false,
        )
    }

    /**
     * Scenic Bam-e Tehran Home menu backdrop:
     * Towering illuminated Milad Tower, snow-capped Alborz mountains, warmly-lit skyline,
     * golden sunset sky with gentle gliding birds, parked player car, and a confident
     * Iranian driver standing right beside it!
     */
    private fun renderHomeScenicScene() {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        val homeMood = sampleMood(IranEnvironment.TEHRAN_HEMMAT, 4f)
        drawSky(mood = homeMood, horizonY = 0.50f)

        val isPortrait = screenAspect < 0.78f
        val fov = if (isPortrait) 48f else 42f
        Matrix.perspectiveM(projMatrix, 0, fov, screenAspect, 0.5f, 220f)
        val t = sim.worldTime
        val swayX = sin(t * 0.42f) * 0.24f
        val swayY = sin(t * 0.65f) * 0.06f
        val camDist = if (isPortrait) 9.8f else 7.9f
        val camX = 0.28f + swayX
        val camY = 1.92f + swayY
        val camZ = camDist
        Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, 0.20f, 1.38f, 0f, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        // Scenic low-fog panorama pass: Milad Tower + Alborz mountains + Tehran plaza terrace
        applyLitUniforms(
            env = IranEnvironment.TEHRAN_HEMMAT,
            mood = homeMood,
            camX = camX, camY = camY, camZ = camZ,
            fogDensity = 0.0022f,
            specular = 0.45f,
        )
        GLES20.glUniformMatrix4fv(uVp, 1, false, vpMatrix, 0)
        setLitHillUniforms(enabled = false, IranEnvironment.TEHRAN_HEMMAT, 0.0)
        GLES20.glUniform3f(uSunDir, 0.42f, 0.54f, 0.72f)
        GLES20.glUniform3f(uSunColor, 1.0f, 0.86f, 0.64f)
        GLES20.glUniform1f(uSunIntensity, 1.15f)
        GLES20.glUniform1f(uAmbientIntensity, 0.68f)

        // Snow-capped Alborz mountains behind Milad Tower
        drawMesh(getMountainSnow(), -48f, -12f, -135f, 0f, 18f, 0f, 1.05f)
        drawMesh(getMountainSnow(), -4f, -13f, -152f, 0f, 40f, 0f, 0.92f)
        drawMesh(getMountainSnow(), 48f, -12f, -138f, 0f, -22f, 0f, 1.00f)

        // Iconic illuminated Milad Tower rising proudly right behind the parked car & driver!
        val towerX = if (isPortrait) 0.55f else 1.4f
        val towerScale = if (isPortrait) 0.21f else 0.20f
        drawMesh(getMilad(), towerX, -8.5f, -88f, 0f, 12f, 0f, towerScale)

        // Gentle distant birds gliding across the golden Tehran sunset sky
        val birdCycle = ((t * 4.5f) % 86f) - 43f
        val bBody = getBirdBody()
        val wL = getBirdWingLeft()
        val wR = getBirdWingRight()
        val flock = arrayOf(
            floatArrayOf(0f, 0f, 0f, 0f),
            floatArrayOf(-3.2f, 0.8f, -2f, 0.8f),
            floatArrayOf(-3.6f, -0.6f, 2f, 1.6f),
            floatArrayOf(-6.4f, 1.2f, -4f, 2.5f),
        )
        for (off in flock) {
            val flap = sin(t * 7.2f + off[3]) * 36f
            val bx = birdCycle + off[0]
            val by = 18.5f + off[1] + sin(t * 7.2f + off[3]) * 0.25f
            val bz = -68f + off[2]
            drawMesh(bBody, bx, by, bz, 0f, 0f, 0f, 0.82f)
            drawMesh(wL, bx, by, bz, flap, 0f, 0f, 0.82f)
            drawMesh(wR, bx, by, bz, -flap, 0f, 0f, 0.82f)
        }

        // Paved scenic overlook terrace, stone parapet, bollards, street lamps, cypresses & skyline
        drawMesh(getHomePlaza(), 0f, 0f, 0f, 0f, 0f, 0f, 1f)

        // Grounded pure-dark contact shadows beneath parked car & standing driver
        val carX = if (isPortrait) -0.58f else -0.82f
        val carZ = -0.15f
        val carYaw = 148f
        val driverX = if (isPortrait) 1.48f else 1.62f
        val driverZ = 0.72f
        val driverYaw = -16f

        val sh = ensureShadowShader()
        val qBuf = shadowQuadBuf
        if (sh != null && qBuf != null) {
            GLES20.glEnable(GLES20.GL_BLEND)
            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
            GLES20.glEnable(GLES20.GL_POLYGON_OFFSET_FILL)
            GLES20.glPolygonOffset(-3f, -3f)
            GLES20.glDepthMask(false)
            sh.use()
            GLES20.glUniformMatrix4fv(sVp, 1, false, vpMatrix, 0)
            setShadowHillUniforms(enabled = false, IranEnvironment.TEHRAN_HEMMAT, 0.0)
            GLES20.glUniform3f(sCamPos, camX, camY, camZ)
            GLES20.glUniform1f(sStrength, 0.94f)
            qBuf.position(0)
            GLES20.glVertexAttribPointer(sPos, 3, GLES20.GL_FLOAT, false, 0, qBuf)
            GLES20.glEnableVertexAttribArray(sPos)
            drawShadowOval(carX, 0.018f, carZ, carYaw, 2.55f, 5.15f)
            drawShadowOval(driverX, 0.018f, driverZ, driverYaw, 0.98f, 0.98f)
            GLES20.glDepthMask(true)
            GLES20.glDisable(GLES20.GL_POLYGON_OFFSET_FILL)
            GLES20.glDisable(GLES20.GL_BLEND)
        }

        // Player car parked at a striking front-3/4 hero angle with metallic clearcoat sheen
        applyLitUniforms(
            env = IranEnvironment.TEHRAN_HEMMAT,
            mood = homeMood,
            camX = camX, camY = camY, camZ = camZ,
            fogDensity = 0.0022f,
            specular = 1.55f,
        )
        GLES20.glUniformMatrix4fv(uVp, 1, false, vpMatrix, 0)
        setLitHillUniforms(enabled = false, IranEnvironment.TEHRAN_HEMMAT, 0.0)
        GLES20.glUniform3f(uSunDir, 0.42f, 0.54f, 0.72f)
        GLES20.glUniform3f(uSunColor, 1.0f, 0.90f, 0.72f)
        GLES20.glUniform1f(uSunIntensity, 1.22f)
        GLES20.glUniform1f(uAmbientIntensity, 0.70f)

        val geo = getOrBuildPlayerGeo()
        drawCar(
            geo = geo,
            x = carX,
            y = 0f,
            z = carZ,
            yawDeg = carYaw,
            rollDeg = 0f,
            pitchDeg = 0f,
            wheelSpinRad = 0f,
            braking = false,
            nitroFlame = false,
        )

        // Hero Iranian driver standing confidently beside the car with subtle idle breathing
        GLES20.glUniform1f(uSpecularStrength, 0.55f)
        drawHeroDriver(getHeroDriver(), driverX, 0f, driverZ, driverYaw, t)
    }

    private fun drawHeroDriver(
        parts: PedestrianMeshFactory.PedestrianParts,
        x: Float, y: Float, z: Float,
        yawDeg: Float,
        timeSec: Float,
    ) {
        val sc = parts.heightScale
        val breathe = sin(timeSec * 1.85f) * 0.012f
        val subtleSway = sin(timeSec * 0.95f) * 1.6f
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y + breathe, z)
        Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        Matrix.rotateM(modelMatrix, 0, subtleSway, 0f, 0f, 1f)
        Matrix.scaleM(modelMatrix, 0, sc, sc, sc)
        submitMesh(parts.bodyMesh)

        val yawRad = Math.toRadians(yawDeg.toDouble()).toFloat()
        val cosY = cos(yawRad)
        val sinY = sin(yawRad)
        // Slight confident wide stance (zero overlap, feet firmly planted on terrace at y = 0)
        drawLimb(parts.legMesh, x, y + 0.86f * sc, z, yawDeg, -0.115f * sc, cosY, sinY, -3f, sc)
        drawLimb(parts.legMesh, x, y + 0.86f * sc, z, yawDeg, 0.115f * sc, cosY, sinY, 4f, sc)
        // Relaxed heroic arms angled slightly outward away from jacket
        val armOff = 0.258f * sc
        drawLimb(parts.armMesh, x, y + 1.35f * sc + breathe, z, yawDeg, -armOff, cosY, sinY, -8f + subtleSway, sc)
        drawLimb(parts.armMesh, x, y + 1.35f * sc + breathe, z, yawDeg, armOff, cosY, sinY, 10f - subtleSway, sc)
    }

    private fun drawCar(
        geo: CarMeshFactory.CarGeometry,
        x: Float, y: Float, z: Float,
        yawDeg: Float,
        rollDeg: Float,
        pitchDeg: Float,
        wheelSpinRad: Float,
        braking: Boolean,
        nitroFlame: Boolean,
    ) {
        // Wheels (pitched cleanly along hill slope around world-X before yaw!)
        val spinDeg = Math.toDegrees(wheelSpinRad.toDouble()).toFloat()
        val yawRad = Math.toRadians(yawDeg.toDouble()).toFloat()
        val pitchRad = Math.toRadians(pitchDeg.toDouble()).toFloat()
        val cosY = cos(yawRad)
        val sinY = sin(yawRad)
        val sinP = sin(pitchRad)
        for (wa in geo.wheelAnchors) {
            val lx = wa.x * cosY + wa.z * sinY
            val lz = -wa.x * sinY + wa.z * cosY
            val wy = y + wa.y - lz * sinP
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, x + lx, wy, z + lz)
            if (pitchDeg != 0f) Matrix.rotateM(modelMatrix, 0, pitchDeg, 1f, 0f, 0f)
            Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
            Matrix.rotateM(modelMatrix, 0, -spinDeg, 1f, 0f, 0f)
            submitMesh(geo.wheelMesh)
        }

        // Body (lowered by rideHeightLower کف‌خواب + pitched smoothly uphill/downhill)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y + geo.bodyDropOffsetY, z)
        if (pitchDeg != 0f) Matrix.rotateM(modelMatrix, 0, pitchDeg, 1f, 0f, 0f)
        Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        Matrix.rotateM(modelMatrix, 0, rollDeg, 0f, 0f, 1f)
        submitMesh(geo.bodyMesh)

        if (braking) {
            submitMesh(geo.brakeLightMesh)
        }

        if (nitroFlame) {
            val flicker = 0.85f + sin(sim.worldTime * 55f) * 0.25f
            drawFlame(x, y + geo.bodyDropOffsetY + 0.30f, z, yawDeg, pitchDeg, -0.45f, 2.25f, flicker)
            drawFlame(x, y + geo.bodyDropOffsetY + 0.30f, z, yawDeg, pitchDeg, 0.45f, 2.25f, flicker)
        }
    }

    private fun drawFlame(
        cx: Float, cy: Float, cz: Float,
        yawDeg: Float, pitchDeg: Float,
        offsetX: Float, offsetZ: Float,
        scale: Float,
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, cx, cy, cz)
        if (pitchDeg != 0f) Matrix.rotateM(modelMatrix, 0, pitchDeg, 1f, 0f, 0f)
        Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        Matrix.translateM(modelMatrix, 0, offsetX, 0f, offsetZ)
        Matrix.rotateM(modelMatrix, 0, 90f, 1f, 0f, 0f)
        Matrix.scaleM(modelMatrix, 0, 1f, scale, 1f)
        submitMesh(getFlame())
    }

    private fun drawMesh(
        mesh: GpuMesh,
        x: Float, y: Float, z: Float,
        rx: Float, ry: Float, rz: Float,
        scale: Float,
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        if (ry != 0f) Matrix.rotateM(modelMatrix, 0, ry, 0f, 1f, 0f)
        if (rx != 0f) Matrix.rotateM(modelMatrix, 0, rx, 1f, 0f, 0f)
        if (rz != 0f) Matrix.rotateM(modelMatrix, 0, rz, 0f, 0f, 1f)
        if (scale != 1f) Matrix.scaleM(modelMatrix, 0, scale, scale, scale)
        submitMesh(mesh)
    }

    private fun drawPedestrian(
        parts: PedestrianMeshFactory.PedestrianParts,
        x: Float, y: Float, z: Float,
        yawDeg: Float,
        swingDeg: Float,
    ) {
        val sc = parts.heightScale
        val leanDeg = 3.5f
        val swayDeg = swingDeg * 0.11f
        // Sculpted torso + head with subtle forward lean & shoulder sway
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        if (yawDeg != 0f) Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        Matrix.rotateM(modelMatrix, 0, leanDeg, 1f, 0f, 0f)
        Matrix.rotateM(modelMatrix, 0, swayDeg, 0f, 0f, 1f)
        Matrix.scaleM(modelMatrix, 0, sc, sc, sc)
        submitMesh(parts.bodyMesh)

        val yawRad = Math.toRadians(yawDeg.toDouble()).toFloat()
        val cosY = cos(yawRad)
        val sinY = sin(yawRad)
        // Left & right legs swinging cleanly around hip pivot (y + 0.86 * sc)
        drawLimb(parts.legMesh, x, y + 0.86f * sc, z, yawDeg, -0.095f * sc, cosY, sinY, swingDeg, sc)
        drawLimb(parts.legMesh, x, y + 0.86f * sc, z, yawDeg, 0.095f * sc, cosY, sinY, -swingDeg, sc)
        // Left & right arms swinging oppositely around sculpted shoulder caps (y + 1.35 * sc)
        val armOff = 0.222f * sc
        drawLimb(parts.armMesh, x, y + 1.35f * sc, z, yawDeg, -armOff, cosY, sinY, -swingDeg * 0.84f, sc)
        drawLimb(parts.armMesh, x, y + 1.35f * sc, z, yawDeg, armOff, cosY, sinY, swingDeg * 0.84f, sc)
    }

    private fun drawLimb(
        mesh: GpuMesh,
        baseX: Float, pivotY: Float, baseZ: Float,
        yawDeg: Float, sideOffsetX: Float,
        cosY: Float, sinY: Float,
        swingXDeg: Float,
        scale: Float,
    ) {
        val lx = baseX + sideOffsetX * cosY
        val lz = baseZ - sideOffsetX * sinY
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, lx, pivotY, lz)
        Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        Matrix.rotateM(modelMatrix, 0, swingXDeg, 1f, 0f, 0f)
        if (scale != 1f) Matrix.scaleM(modelMatrix, 0, scale, scale, scale)
        submitMesh(mesh)
    }

    private fun drawRaceShadowsPass(
        env: IranEnvironment,
        distExact: Double,
        segLenD: Double,
        baseSegIdx: Long,
        peds: List<WorldMeshFactory.PedestrianPlacement>,
        mood: ActiveMood,
        camX: Float, camY: Float, camZ: Float,
        shader: ShaderProgram,
    ) {
        val qBuf = shadowQuadBuf ?: return
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glEnable(GLES20.GL_POLYGON_OFFSET_FILL)
        GLES20.glPolygonOffset(-3f, -3f)
        GLES20.glDepthMask(false)
        shader.use()
        GLES20.glUniformMatrix4fv(sVp, 1, false, vpMatrix, 0)
        setShadowHillUniforms(enabled = true, env, distExact)
        GLES20.glUniform3f(sCamPos, camX, camY, camZ)
        GLES20.glUniform1f(sStrength, 0.96f)
        qBuf.position(0)
        GLES20.glVertexAttribPointer(sPos, 3, GLES20.GL_FLOAT, false, 0, qBuf)
        GLES20.glEnableVertexAttribArray(sPos)

        // Subtle directional sun shadow offset away from the sun vector
        val sunOffX = (-mood.sunDirX * 0.42f).coerceIn(-0.45f, 0.45f)
        val sunOffZ = (-mood.sunDirZ * 0.30f).coerceIn(-0.35f, 0.35f)

        synchronized(sim.traffic) {
            for (car in sim.traffic) {
                if (car.z < -200f || car.z > 22f) continue
                val preset = GameSimulation.TRAFFIC_PRESETS[car.specIndex]
                val yaw = if (car.speed < 0f) 180f else 0f
                drawShadowOval(car.x + sunOffX, 0.028f, car.z + sunOffZ, yaw, preset.width * 1.48f, preset.length * 1.28f)
                drawShadowOval(car.x, 0.032f, car.z, yaw, preset.width * 1.18f, preset.length * 1.06f)
            }
        }
        // Soft grounded contact shadows beneath sidewalk pedestrians
        if (peds.isNotEmpty()) {
            for (i in -1..3) {
                val worldSegId = baseSegIdx + i
                val z = (distExact - worldSegId.toDouble() * segLenD).toFloat()
                for (ped in peds) {
                    val walkDrift = ((sim.worldTime * ped.speed * 0.85f + ped.phase * 2.1f) % 10f) - 5f
                    val pz = z + ped.z + walkDrift * ped.dirSign
                    if (pz < -135f || pz > 16f) continue
                    drawShadowOval(ped.x + sunOffX * 0.35f, 0.232f, pz + sunOffZ * 0.3f, 0f, 0.92f, 0.96f)
                }
            }
        }
        synchronized(sim.hazards) {
            for (h in sim.hazards) {
                if (h.z < -200f || h.z > 18f) continue
                when (h.type) {
                    HazardType.ROADWORK_SIGN -> drawShadowOval(h.x, 0.030f, h.z, 0f, 3.0f, 1.35f)
                    HazardType.CROSSING_PEDESTRIAN -> drawShadowOval(h.x + sunOffX * 0.4f, 0.030f, h.z, 0f, 1.0f, 1.0f)
                    HazardType.POTHOLE -> Unit
                }
            }
        }
        if (cameraMode != CameraMode.HOOD) {
            val yawDeg = Math.toDegrees(sim.playerYaw.toDouble()).toFloat()
            drawShadowOval(sim.playerX + sunOffX, 0.030f, sunOffZ, yawDeg, sim.playerSpec.width * 1.52f, sim.playerSpec.length * 1.30f)
            drawShadowOval(sim.playerX, 0.034f, 0f, yawDeg, sim.playerSpec.width * 1.22f, sim.playerSpec.length * 1.08f)
        }

        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_POLYGON_OFFSET_FILL)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private fun drawShadowOval(x: Float, y: Float, z: Float, yawDeg: Float, width: Float, length: Float) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        if (yawDeg != 0f) Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        Matrix.scaleM(modelMatrix, 0, width, 1f, length)
        GLES20.glUniformMatrix4fv(sModel, 1, false, modelMatrix, 0)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 6)
    }

    private fun drawPersianSignsPass(
        env: IranEnvironment,
        mood: ActiveMood,
        camX: Float, camY: Float, camZ: Float,
        segLenD: Double, distExact: Double, baseSegIdx: Long,
        shader: ShaderProgram,
        bank: PersianSignRenderer.TextureBank,
    ) {
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        shader.use()
        GLES20.glUniform3f(tFogColor, mood.fogRgb.first, mood.fogRgb.second, mood.fogRgb.third)
        GLES20.glUniform3f(tCamPos, camX, camY, camZ)
        GLES20.glUniform1f(tFogDensity, 0.0052f)
        GLES20.glUniform1f(tEmissive, if (env == IranEnvironment.CHALUS_ROAD) 1.05f else 1.15f)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glUniform1i(tTex, 0)
        bank.bindQuad(tPos, tUv)

        for (i in -2..6) {
            val worldSegId = baseSegIdx + i
            val z = (distExact - worldSegId.toDouble() * segLenD).toFloat()
            val segY = RoadProfile.relElevation(distExact, z, env)

            // Overhead highway gantry signs strictly locked to worldSegId & hill height
            if (isGantrySegment(env, worldSegId)) {
                val leftSign = if (env == IranEnvironment.CHALUS_ROAD) {
                    PersianSignRenderer.SignId.GANTRY_CHALUS_LEFT
                } else {
                    PersianSignRenderer.SignId.GANTRY_TEHRAN_LEFT
                }
                val rightSign = if (env == IranEnvironment.CHALUS_ROAD) {
                    PersianSignRenderer.SignId.GANTRY_CHALUS_RIGHT
                } else {
                    PersianSignRenderer.SignId.GANTRY_TEHRAN_RIGHT
                }
                drawSignQuad(bank, leftSign, -3.6f, segY + 7.15f, z + 0.42f, 5.15f, 1.92f)
                drawSignQuad(bank, rightSign, 3.6f, segY + 7.15f, z + 0.42f, 5.15f, 1.92f)
            }

            // Sidewalk shops, bus stop, speed limit, and creator billboards aligned to exact hill height
            for (sp in WorldMeshFactory.signPlacements(env, worldSegId.toInt())) {
                val sz = z + sp.z
                if (sz < -165f || sz > 14f) continue
                val sy = RoadProfile.relElevation(distExact, sz, env) + sp.y
                drawSignQuad(bank, sp.signId, sp.x, sy, sz, sp.width, sp.height)
            }
        }

        // Persian "تعمیرات خیابان" signboards attached onto every active roadwork barricade (exact pitch match!)
        synchronized(sim.hazards) {
            for (h in sim.hazards) {
                if (h.type != HazardType.ROADWORK_SIGN || h.z < -200f || h.z > 18f) continue
                val hy = RoadProfile.relElevation(distExact, h.z, env)
                val hPitch = RoadProfile.pitchDegAt(distExact, h.z, env)
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, bank.getTextureId(PersianSignRenderer.SignId.HAZARD_ROADWORK))
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, h.x, hy, h.z)
                if (hPitch != 0f) Matrix.rotateM(modelMatrix, 0, hPitch, 1f, 0f, 0f)
                Matrix.translateM(modelMatrix, 0, 0f, 1.98f, 0.12f)
                Matrix.scaleM(modelMatrix, 0, 2.30f, 0.90f, 1f)
                Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
                GLES20.glUniformMatrix4fv(tMvp, 1, false, mvpMatrix, 0)
                GLES20.glUniformMatrix4fv(tModel, 1, false, modelMatrix, 0)
                GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 6)
            }
        }
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private fun drawSignQuad(
        bank: PersianSignRenderer.TextureBank,
        id: PersianSignRenderer.SignId,
        x: Float, y: Float, z: Float,
        w: Float, h: Float,
    ) {
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, bank.getTextureId(id))
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.scaleM(modelMatrix, 0, w, h, 1f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(tMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(tModel, 1, false, modelMatrix, 0)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 6)
    }

    private fun drawSkyObjectsPass(
        env: IranEnvironment,
        mood: ActiveMood,
        camX: Float, camY: Float, camZ: Float,
    ) {
        synchronized(sim.skyObjects) {
            if (sim.skyObjects.isEmpty()) return
            // Crisp low fog density so distant planes & birds stay vivid against the sky gradient
            applyLitUniforms(env, mood, camX, camY, camZ, fogDensity = 0.0012f, specular = 0.55f)
            GLES20.glUniformMatrix4fv(uVp, 1, false, vpMatrix, 0)
            setLitHillUniforms(enabled = false, env, sim.distanceMetersExact)

            val flockOffsets = arrayOf(
                floatArrayOf(0f, 0f, 0f, 0f),
                floatArrayOf(-3.4f, 0.9f, -2.8f, 0.7f),
                floatArrayOf(-3.8f, -0.5f, 2.9f, 1.5f),
                floatArrayOf(-6.8f, 1.4f, -5.6f, 2.3f),
                floatArrayOf(-7.1f, -0.9f, 5.4f, 3.1f),
                floatArrayOf(-10.0f, 0.5f, -8.2f, 3.9f),
            )

            for (obj in sim.skyObjects) {
                val facingLeft = obj.vx < 0f
                val yawDeg = if (facingLeft) 180f else 0f
                val dirSign = if (facingLeft) -1f else 1f
                when (obj.type) {
                    SkyObjectType.BIRD_FLOCK -> {
                        val bBody = getBirdBody()
                        val wL = getBirdWingLeft()
                        val wR = getBirdWingRight()
                        for (off in flockOffsets) {
                            val phase = obj.flapPhase + off[3]
                            val flapDeg = sin(phase) * 38f
                            val bobY = sin(phase) * 0.35f
                            val bx = obj.x + off[0] * dirSign
                            val by = obj.y + off[1] + bobY
                            val bz = obj.z + off[2]
                            val sc = obj.scale * 1.15f
                            drawMesh(bBody, bx, by, bz, 0f, yawDeg, 0f, sc)
                            drawMesh(wL, bx, by, bz, flapDeg, yawDeg, 0f, sc)
                            drawMesh(wR, bx, by, bz, -flapDeg, yawDeg, 0f, sc)
                        }
                    }
                    SkyObjectType.AIRPLANE -> {
                        val pBody = getAirplaneBody()
                        val sc = obj.scale * 1.1f
                        // Slight gentle bank angle gives dynamic aerial realism
                        val bankDeg = if (facingLeft) -5f else 5f
                        drawMesh(pBody, obj.x, obj.y, obj.z, bankDeg, yawDeg, 0f, sc)
                        if (sin(obj.flapPhase) > 0.55f) {
                            drawMesh(getAirplaneStrobe(), obj.x, obj.y, obj.z, bankDeg, yawDeg, 0f, sc)
                        }
                    }
                }
            }
        }
    }

    private fun submitMesh(mesh: GpuMesh) {
        GLES20.glUniformMatrix4fv(uModel, 1, false, modelMatrix, 0)
        // Upper 3x3 normal matrix (model uses uniform scale/rotations)
        normalMatrix[0] = modelMatrix[0]; normalMatrix[1] = modelMatrix[1]; normalMatrix[2] = modelMatrix[2]
        normalMatrix[3] = modelMatrix[4]; normalMatrix[4] = modelMatrix[5]; normalMatrix[5] = modelMatrix[6]
        normalMatrix[6] = modelMatrix[8]; normalMatrix[7] = modelMatrix[9]; normalMatrix[8] = modelMatrix[10]
        GLES20.glUniformMatrix3fv(uNormal, 1, false, normalMatrix, 0)
        mesh.bindAndDraw(aPos, aNormal, aColor, aEmissive)
    }
}
