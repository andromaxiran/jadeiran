package com.example.engine

import com.example.data.CarBodyType
import com.example.data.CarPaint
import com.example.data.CarSpec
import com.example.data.RimStyle
import kotlin.math.cos
import kotlin.math.sin

/**
 * High-detail 3D automotive mesh factory for iconic Iranian cars.
 * Features multi-slice sculpted curved bodies, recessed dark wheel wells, fender arch flares,
 * separated tinted windows with chrome trim & B-pillars, sculpted wing mirrors, door handles,
 * chrome grille slats, projector headlights, DRLs, fog lights, multi-zone taillights, exhausts,
 * and smooth 22-segment alloy wheels with visible brake discs & red sport calipers!
 */
object CarMeshFactory {

    data class WheelAnchor(val x: Float, val y: Float, val z: Float, val radius: Float, val width: Float)

    data class CarGeometry(
        val bodyMesh: GpuMesh,
        val brakeLightMesh: GpuMesh,
        val wheelMesh: GpuMesh,
        val shadowMesh: GpuMesh,
        val wheelAnchors: List<WheelAnchor>,
        val bodyDropOffsetY: Float,
    )

    private data class Slice(
        val z: Float,
        val yBot: Float,
        val yTop: Float,
        val hwBot: Float,
        val hwTop: Float,
    )

    fun buildCar(
        spec: CarSpec,
        paint: CarPaint,
        rim: RimStyle,
        rideHeightLower: Float,
        isPlayer: Boolean = true,
    ): CarGeometry {
        val b = MeshBuilder()
        val br = MeshBuilder()
        val r = paint.r; val g = paint.g; val bl = paint.b
        val hw = spec.width * 0.5f
        val hl = spec.length * 0.5f
        val drop = rideHeightLower * 0.16f

        val winR = 0.06f; val winG = 0.11f; val winB = 0.17f
        val darkR = 0.07f; val darkG = 0.08f; val darkB = 0.10f
        val trimR = 0.14f; val trimG = 0.16f; val trimB = 0.19f
        val chromeR = 0.84f; val chromeG = 0.87f; val chromeB = 0.92f

        val wheelRadius: Float
        val wheelWidth = 0.23f
        val wheelFrontZ: Float
        val wheelRearZ: Float
        var roofTopY = 1.42f
        var beltTopY = 0.88f

        when (spec.bodyType) {
            CarBodyType.PRIDE_131 -> {
                wheelRadius = 0.30f; wheelFrontZ = -1.24f; wheelRearZ = 1.24f
                beltTopY = 0.85f; roofTopY = 1.40f
                val lowerSlices = listOf(
                    Slice(-hl, 0.28f, 0.62f, hw * 0.88f, hw * 0.85f),
                    Slice(-hl + 0.22f, 0.24f, 0.72f, hw * 0.98f, hw * 0.94f),
                    Slice(-hl + 0.94f, 0.23f, beltTopY, hw * 1.00f, hw * 0.96f),
                    Slice(0f, 0.23f, beltTopY, hw * 1.00f, hw * 0.96f),
                    Slice(hl - 0.82f, 0.23f, beltTopY + 0.01f, hw * 0.99f, hw * 0.95f),
                    Slice(hl - 0.20f, 0.25f, 0.80f, hw * 0.96f, hw * 0.92f),
                    Slice(hl, 0.30f, 0.74f, hw * 0.89f, hw * 0.86f),
                )
                loftChain(b, lowerSlices, r, g, bl)
                val cabin = listOf(
                    Slice(-0.84f, beltTopY - 0.02f, beltTopY + 0.06f, hw * 0.92f, hw * 0.88f),
                    Slice(-0.46f, beltTopY - 0.02f, roofTopY - 0.02f, hw * 0.92f, hw * 0.76f),
                    Slice(0.28f, beltTopY - 0.02f, roofTopY, hw * 0.92f, hw * 0.76f),
                    Slice(0.76f, beltTopY - 0.02f, roofTopY - 0.02f, hw * 0.92f, hw * 0.76f),
                    Slice(1.06f, beltTopY - 0.02f, beltTopY + 0.06f, hw * 0.92f, hw * 0.86f),
                )
                loftChain(b, cabin, r, g, bl)
                addSculptedWindows(b, -0.84f, -0.46f, 0.76f, 1.06f, beltTopY + 0.04f, roofTopY - 0.05f, hw * 0.93f, hw * 0.77f, winR, winG, winB, chromeTrim = false)
                // Classic bumpers with recessed plate & grille
                b.addBox(0f, 0.34f, -hl - 0.04f, spec.width * 0.97f, 0.17f, 0.18f, darkR, darkG, darkB)
                b.addBox(0f, 0.36f, hl + 0.04f, spec.width * 0.97f, 0.17f, 0.18f, darkR, darkG, darkB)
                b.addBox(0f, 0.56f, -hl + 0.01f, 0.72f, 0.15f, 0.06f, darkR, darkG, darkB)
                b.addBox(0f, 0.56f, -hl - 0.02f, 0.68f, 0.025f, 0.04f, chromeR, chromeG, chromeB)
                addDetailedHeadlights(b, -hl + 0.01f, 0.56f, 0.56f, 0.31f, 0.13f, drl = false, fogY = 0.34f, fogX = 0.60f)
                b.addBox(-0.74f, 0.56f, -hl + 0.02f, 0.09f, 0.11f, 0.05f, 1.0f, 0.55f, 0.08f, 0.7f)
                b.addBox(0.74f, 0.56f, -hl + 0.02f, 0.09f, 0.11f, 0.05f, 1.0f, 0.55f, 0.08f, 0.7f)
                addDetailedTaillights(b, br, hl + 0.01f, 0.62f, 0.58f, 0.30f, 0.15f, ledBar = false)
                addDoorDetails(b, hw, 0.72f, -0.35f, 0.48f, trimR, trimG, trimB, isTwoDoor = false)
                b.addBox(0f, 0.25f, hl + 0.05f, 0.07f, 0.07f, 0.12f, chromeR, chromeG, chromeB)
            }

            CarBodyType.PEUGEOT_206 -> {
                wheelRadius = 0.32f; wheelFrontZ = -1.24f; wheelRearZ = 1.24f
                beltTopY = 0.85f; roofTopY = 1.42f
                val lowerSlices = listOf(
                    Slice(-hl, 0.26f, 0.52f, hw * 0.84f, hw * 0.82f),
                    Slice(-hl + 0.28f, 0.22f, 0.68f, hw * 0.97f, hw * 0.93f),
                    Slice(-hl + 1.08f, 0.22f, beltTopY, hw * 1.01f, hw * 0.96f),
                    Slice(0.25f, 0.22f, beltTopY + 0.02f, hw * 1.01f, hw * 0.96f),
                    Slice(hl - 0.32f, 0.24f, 0.88f, hw * 0.97f, hw * 0.92f),
                    Slice(hl, 0.30f, 0.80f, hw * 0.89f, hw * 0.86f),
                )
                loftChain(b, lowerSlices, r, g, bl)
                val cabin = listOf(
                    Slice(-0.82f, beltTopY - 0.02f, beltTopY + 0.06f, hw * 0.93f, hw * 0.88f),
                    Slice(-0.22f, beltTopY - 0.02f, roofTopY, hw * 0.93f, hw * 0.76f),
                    Slice(0.88f, beltTopY, roofTopY - 0.01f, hw * 0.92f, hw * 0.75f),
                    Slice(hl - 0.26f, beltTopY + 0.02f, roofTopY - 0.06f, hw * 0.90f, hw * 0.73f),
                    Slice(hl - 0.02f, 0.84f, 0.92f, hw * 0.88f, hw * 0.84f),
                )
                loftChain(b, cabin, r, g, bl)
                addSculptedWindows(b, -0.82f, -0.22f, hl - 0.26f, hl - 0.04f, beltTopY + 0.04f, roofTopY - 0.05f, hw * 0.93f, hw * 0.76f, winR, winG, winB, chromeTrim = false)
                // Glossy roof spoiler & antenna
                b.addBox(0f, roofTopY - 0.02f, hl - 0.22f, spec.width * 0.74f, 0.055f, 0.18f, darkR, darkG, darkB)
                b.addBox(0f, roofTopY + 0.10f, -0.05f, 0.02f, 0.22f, 0.02f, darkR, darkG, darkB)
                // Sport honeycomb intake bumper & fogs
                b.addBox(0f, 0.30f, -hl - 0.03f, spec.width * 0.88f, 0.16f, 0.12f, r * 0.90f, g * 0.90f, bl * 0.90f)
                b.addBox(0f, 0.31f, -hl - 0.06f, 0.98f, 0.12f, 0.06f, darkR, darkG, darkB)
                addDetailedHeadlights(b, -hl + 0.04f, 0.56f, 0.58f, 0.36f, 0.13f, drl = true, fogY = 0.31f, fogX = 0.64f)
                addDetailedTaillights(b, br, hl + 0.01f, 0.68f, 0.62f, 0.28f, 0.24f, ledBar = false)
                addDoorDetails(b, hw, 0.72f, -0.15f, 0.52f, trimR, trimG, trimB, isTwoDoor = false)
                b.addCylinderZ(0.42f, 0.24f, hl + 0.06f, 0.048f, 0.14f, 12, chromeR, chromeG, chromeB)
            }

            CarBodyType.PEUGEOT_405 -> {
                wheelRadius = 0.33f; wheelFrontZ = -1.36f; wheelRearZ = 1.38f
                beltTopY = 0.86f; roofTopY = 1.40f
                val lowerSlices = listOf(
                    Slice(-hl, 0.27f, 0.58f, hw * 0.90f, hw * 0.88f),
                    Slice(-hl + 0.26f, 0.23f, 0.71f, hw * 0.98f, hw * 0.95f),
                    Slice(-hl + 1.26f, 0.23f, beltTopY, hw * 1.00f, hw * 0.97f),
                    Slice(0.20f, 0.23f, beltTopY, hw * 1.00f, hw * 0.97f),
                    Slice(hl - 0.86f, 0.23f, beltTopY + 0.01f, hw * 0.99f, hw * 0.96f),
                    Slice(hl - 0.22f, 0.25f, 0.85f, hw * 0.97f, hw * 0.93f),
                    Slice(hl, 0.30f, 0.78f, hw * 0.91f, hw * 0.88f),
                )
                loftChain(b, lowerSlices, r, g, bl)
                val cabin = listOf(
                    Slice(-0.80f, beltTopY - 0.02f, beltTopY + 0.06f, hw * 0.93f, hw * 0.88f),
                    Slice(-0.34f, beltTopY - 0.02f, roofTopY, hw * 0.93f, hw * 0.76f),
                    Slice(0.74f, beltTopY - 0.02f, roofTopY, hw * 0.93f, hw * 0.76f),
                    Slice(1.18f, beltTopY - 0.02f, beltTopY + 0.06f, hw * 0.92f, hw * 0.86f),
                )
                loftChain(b, cabin, r, g, bl)
                addSculptedWindows(b, -0.80f, -0.34f, 0.74f, 1.18f, beltTopY + 0.04f, roofTopY - 0.05f, hw * 0.94f, hw * 0.77f, winR, winG, winB, chromeTrim = false)
                // Classic side moulding strip + black bumpers
                b.addBox(-hw - 0.008f, 0.54f, 0f, 0.03f, 0.065f, spec.length * 0.78f, darkR, darkG, darkB)
                b.addBox(hw + 0.008f, 0.54f, 0f, 0.03f, 0.065f, spec.length * 0.78f, darkR, darkG, darkB)
                b.addBox(0f, 0.35f, -hl - 0.04f, spec.width * 0.97f, 0.17f, 0.16f, darkR, darkG, darkB)
                b.addBox(0f, 0.38f, hl + 0.04f, spec.width * 0.97f, 0.17f, 0.16f, darkR, darkG, darkB)
                b.addBox(0f, 0.56f, -hl - 0.01f, 0.78f, 0.15f, 0.05f, darkR, darkG, darkB)
                b.addBox(0f, 0.56f, -hl - 0.025f, 0.76f, 0.025f, 0.04f, chromeR, chromeG, chromeB)
                addDetailedHeadlights(b, -hl - 0.01f, 0.56f, 0.57f, 0.42f, 0.14f, drl = false, fogY = 0.34f, fogX = 0.62f)
                // Classic full-width ribbed 405 taillight strip
                b.addBox(0f, 0.67f, hl + 0.01f, spec.width * 0.92f, 0.18f, 0.05f, 0.42f, 0.05f, 0.07f, 0.22f)
                addDetailedTaillights(b, br, hl + 0.02f, 0.67f, 0.64f, 0.38f, 0.16f, ledBar = false)
                addDoorDetails(b, hw, 0.73f, -0.28f, 0.58f, trimR, trimG, trimB, isTwoDoor = false)
                b.addCylinderZ(0.45f, 0.24f, hl + 0.07f, 0.05f, 0.15f, 12, chromeR, chromeG, chromeB)
            }

            CarBodyType.SAINA_S -> {
                wheelRadius = 0.32f; wheelFrontZ = -1.28f; wheelRearZ = 1.28f
                beltTopY = 0.89f; roofTopY = 1.46f
                val lowerSlices = listOf(
                    Slice(-hl, 0.28f, 0.60f, hw * 0.88f, hw * 0.85f),
                    Slice(-hl + 0.24f, 0.24f, 0.74f, hw * 0.98f, hw * 0.94f),
                    Slice(-hl + 1.08f, 0.24f, beltTopY, hw * 1.00f, hw * 0.96f),
                    Slice(0.25f, 0.24f, beltTopY + 0.03f, hw * 1.00f, hw * 0.96f),
                    Slice(hl - 0.74f, 0.24f, beltTopY + 0.05f, hw * 0.99f, hw * 0.95f),
                    Slice(hl - 0.20f, 0.27f, 0.90f, hw * 0.96f, hw * 0.91f),
                    Slice(hl, 0.32f, 0.84f, hw * 0.89f, hw * 0.85f),
                )
                loftChain(b, lowerSlices, r, g, bl)
                val cabin = listOf(
                    Slice(-0.76f, beltTopY - 0.02f, beltTopY + 0.06f, hw * 0.93f, hw * 0.88f),
                    Slice(-0.28f, beltTopY - 0.02f, roofTopY, hw * 0.93f, hw * 0.76f),
                    Slice(0.68f, beltTopY, roofTopY - 0.01f, hw * 0.92f, hw * 0.76f),
                    Slice(1.12f, beltTopY + 0.02f, beltTopY + 0.08f, hw * 0.91f, hw * 0.85f),
                )
                loftChain(b, cabin, r, g, bl)
                addSculptedWindows(b, -0.76f, -0.28f, 0.68f, 1.12f, beltTopY + 0.05f, roofTopY - 0.05f, hw * 0.93f, hw * 0.77f, winR, winG, winB, chromeTrim = true)
                b.addBox(0f, 0.54f, -hl - 0.018f, 0.86f, 0.22f, 0.06f, darkR, darkG, darkB)
                b.addBox(0f, 0.64f, -hl - 0.025f, 0.88f, 0.035f, 0.05f, chromeR, chromeG, chromeB)
                b.addBox(0f, 0.34f, -hl - 0.02f, 0.92f, 0.14f, 0.06f, darkR, darkG, darkB)
                addDetailedHeadlights(b, -hl - 0.01f, 0.61f, 0.61f, 0.35f, 0.13f, drl = true, fogY = 0.35f, fogX = 0.64f)
                addDetailedTaillights(b, br, hl + 0.01f, 0.71f, 0.60f, 0.38f, 0.15f, ledBar = true)
                addDoorDetails(b, hw, 0.76f, -0.24f, 0.54f, chromeR, chromeG, chromeB, isTwoDoor = false)
                b.addCylinderZ(0.45f, 0.25f, hl + 0.06f, 0.05f, 0.14f, 12, chromeR, chromeG, chromeB)
            }

            CarBodyType.SAMAND_LX -> {
                wheelRadius = 0.34f; wheelFrontZ = -1.38f; wheelRearZ = 1.40f
                beltTopY = 0.92f; roofTopY = 1.49f
                val lowerSlices = listOf(
                    Slice(-hl, 0.28f, 0.62f, hw * 0.91f, hw * 0.89f),
                    Slice(-hl + 0.26f, 0.24f, 0.76f, hw * 0.99f, hw * 0.96f),
                    Slice(-hl + 1.24f, 0.24f, beltTopY, hw * 1.01f, hw * 0.98f),
                    Slice(0.24f, 0.24f, beltTopY + 0.03f, hw * 1.01f, hw * 0.98f),
                    Slice(hl - 0.84f, 0.24f, beltTopY + 0.04f, hw * 1.00f, hw * 0.97f),
                    Slice(hl - 0.22f, 0.27f, 0.91f, hw * 0.97f, hw * 0.93f),
                    Slice(hl, 0.32f, 0.84f, hw * 0.91f, hw * 0.88f),
                )
                loftChain(b, lowerSlices, r, g, bl)
                val cabin = listOf(
                    Slice(-0.82f, beltTopY - 0.02f, beltTopY + 0.06f, hw * 0.93f, hw * 0.88f),
                    Slice(-0.34f, beltTopY - 0.02f, roofTopY, hw * 0.93f, hw * 0.78f),
                    Slice(0.76f, beltTopY, roofTopY - 0.01f, hw * 0.93f, hw * 0.78f),
                    Slice(1.18f, beltTopY + 0.01f, beltTopY + 0.07f, hw * 0.92f, hw * 0.86f),
                )
                loftChain(b, cabin, r, g, bl)
                addSculptedWindows(b, -0.82f, -0.34f, 0.76f, 1.18f, beltTopY + 0.05f, roofTopY - 0.05f, hw * 0.94f, hw * 0.79f, winR, winG, winB, chromeTrim = true)
                // Signature wide Samand LX chrome grille
                b.addBox(0f, 0.57f, -hl - 0.02f, 0.92f, 0.17f, 0.06f, darkR, darkG, darkB)
                b.addBox(0f, 0.58f, -hl - 0.032f, 0.88f, 0.035f, 0.05f, chromeR, chromeG, chromeB)
                b.addBox(0f, 0.52f, -hl - 0.03f, 0.84f, 0.022f, 0.04f, chromeR, chromeG, chromeB)
                addDetailedHeadlights(b, -hl - 0.01f, 0.58f, 0.63f, 0.36f, 0.16f, drl = true, fogY = 0.34f, fogX = 0.66f)
                b.addBox(0f, 0.81f, hl + 0.015f, 0.86f, 0.04f, 0.05f, chromeR, chromeG, chromeB)
                addDetailedTaillights(b, br, hl + 0.015f, 0.69f, 0.64f, 0.40f, 0.18f, ledBar = true)
                addDoorDetails(b, hw, 0.78f, -0.28f, 0.60f, chromeR, chromeG, chromeB, isTwoDoor = false)
                b.addCylinderZ(0.48f, 0.25f, hl + 0.07f, 0.055f, 0.15f, 12, chromeR, chromeG, chromeB)
            }

            CarBodyType.PARS_ELX -> {
                wheelRadius = 0.34f; wheelFrontZ = -1.38f; wheelRearZ = 1.40f
                beltTopY = 0.86f; roofTopY = 1.40f
                val lowerSlices = listOf(
                    Slice(-hl, 0.25f, 0.56f, hw * 0.90f, hw * 0.87f),
                    Slice(-hl + 0.28f, 0.22f, 0.70f, hw * 0.99f, hw * 0.96f),
                    Slice(-hl + 1.28f, 0.22f, beltTopY, hw * 1.01f, hw * 0.98f),
                    Slice(0.24f, 0.22f, beltTopY + 0.02f, hw * 1.01f, hw * 0.98f),
                    Slice(hl - 0.86f, 0.22f, beltTopY + 0.03f, hw * 1.00f, hw * 0.96f),
                    Slice(hl - 0.20f, 0.24f, 0.87f, hw * 0.97f, hw * 0.93f),
                    Slice(hl, 0.28f, 0.81f, hw * 0.91f, hw * 0.88f),
                )
                loftChain(b, lowerSlices, r, g, bl)
                val cabin = listOf(
                    Slice(-0.86f, beltTopY - 0.02f, beltTopY + 0.06f, hw * 0.93f, hw * 0.88f),
                    Slice(-0.34f, beltTopY - 0.02f, roofTopY, hw * 0.93f, hw * 0.76f),
                    Slice(0.76f, beltTopY - 0.01f, roofTopY - 0.01f, hw * 0.93f, hw * 0.76f),
                    Slice(1.22f, beltTopY, beltTopY + 0.06f, hw * 0.92f, hw * 0.86f),
                )
                loftChain(b, cabin, r, g, bl)
                addSculptedWindows(b, -0.86f, -0.34f, 0.76f, 1.22f, beltTopY + 0.04f, roofTopY - 0.05f, hw * 0.94f, hw * 0.77f, winR, winG, winB, chromeTrim = true)
                // Tinted panoramic sunroof on Pars ELX
                b.addBox(0f, roofTopY + 0.008f, 0.08f, spec.width * 0.56f, 0.02f, 0.76f, winR, winG, winB)
                // Sculpted ELX rear spoiler
                b.addBox(0f, 0.93f, hl - 0.14f, spec.width * 0.90f, 0.05f, 0.15f, r, g, bl)
                b.addBox(-0.56f, 0.88f, hl - 0.14f, 0.06f, 0.09f, 0.10f, darkR, darkG, darkB)
                b.addBox(0.56f, 0.88f, hl - 0.14f, 0.06f, 0.09f, 0.10f, darkR, darkG, darkB)
                // Aggressive sport lower bumper + grille + dual projector lamps
                b.addBox(0f, 0.31f, -hl - 0.04f, spec.width * 0.97f, 0.16f, 0.14f, r * 0.92f, g * 0.92f, bl * 0.92f)
                b.addBox(0f, 0.31f, -hl - 0.07f, 1.04f, 0.12f, 0.06f, darkR, darkG, darkB)
                b.addBox(0f, 0.56f, -hl - 0.02f, 0.82f, 0.14f, 0.06f, darkR, darkG, darkB)
                b.addBox(0f, 0.56f, -hl - 0.032f, 0.80f, 0.03f, 0.04f, chromeR, chromeG, chromeB)
                addDetailedHeadlights(b, -hl - 0.01f, 0.56f, 0.62f, 0.40f, 0.13f, drl = true, fogY = 0.31f, fogX = 0.68f)
                addDetailedTaillights(b, br, hl + 0.015f, 0.68f, 0.64f, 0.42f, 0.18f, ledBar = true)
                addDoorDetails(b, hw, 0.74f, -0.28f, 0.58f, trimR, trimG, trimB, isTwoDoor = false)
                b.addCylinderZ(0.48f, 0.24f, hl + 0.07f, 0.06f, 0.16f, 12, chromeR, chromeG, chromeB)
            }

            CarBodyType.DENA_PLUS -> {
                wheelRadius = 0.35f; wheelFrontZ = -1.40f; wheelRearZ = 1.42f
                beltTopY = 0.90f; roofTopY = 1.42f
                val lowerSlices = listOf(
                    Slice(-hl, 0.25f, 0.58f, hw * 0.90f, hw * 0.86f),
                    Slice(-hl + 0.28f, 0.22f, 0.74f, hw * 1.00f, hw * 0.96f),
                    Slice(-hl + 1.24f, 0.22f, beltTopY, hw * 1.03f, hw * 0.98f),
                    Slice(0.24f, 0.22f, beltTopY + 0.03f, hw * 1.02f, hw * 0.98f),
                    Slice(hl - 0.84f, 0.22f, beltTopY + 0.04f, hw * 1.03f, hw * 0.97f),
                    Slice(hl - 0.20f, 0.25f, 0.91f, hw * 0.98f, hw * 0.92f),
                    Slice(hl, 0.29f, 0.85f, hw * 0.91f, hw * 0.86f),
                )
                loftChain(b, lowerSlices, r, g, bl)
                val cabin = listOf(
                    Slice(-0.80f, beltTopY - 0.02f, beltTopY + 0.06f, hw * 0.93f, hw * 0.88f),
                    Slice(-0.28f, beltTopY - 0.02f, roofTopY, hw * 0.93f, hw * 0.76f),
                    Slice(0.76f, beltTopY, roofTopY - 0.02f, hw * 0.92f, hw * 0.75f),
                    Slice(1.30f, beltTopY + 0.01f, beltTopY + 0.07f, hw * 0.90f, hw * 0.84f),
                )
                loftChain(b, cabin, r, g, bl)
                addSculptedWindows(b, -0.80f, -0.28f, 0.76f, 1.30f, beltTopY + 0.05f, roofTopY - 0.05f, hw * 0.94f, hw * 0.77f, winR, winG, winB, chromeTrim = true)
                // Panoramic glass sunroof + shark-fin antenna
                b.addBox(0f, roofTopY + 0.008f, 0.14f, spec.width * 0.60f, 0.02f, 0.82f, winR, winG, winB)
                b.addBox(0f, roofTopY + 0.05f, 0.76f, 0.04f, 0.09f, 0.14f, r, g, bl)
                // Aggressive hexagonal front grille with chrome surround & louvers
                b.addBox(0f, 0.48f, -hl - 0.03f, 1.00f, 0.36f, 0.06f, darkR, darkG, darkB)
                b.addBox(0f, 0.66f, -hl - 0.038f, 1.04f, 0.038f, 0.06f, chromeR, chromeG, chromeB)
                b.addBox(0f, 0.30f, -hl - 0.038f, 0.88f, 0.035f, 0.06f, chromeR, chromeG, chromeB)
                b.addBox(0f, 0.48f, -hl - 0.036f, 0.92f, 0.025f, 0.05f, chromeR, chromeG, chromeB)
                addDetailedHeadlights(b, -hl - 0.015f, 0.63f, 0.68f, 0.40f, 0.11f, drl = true, fogY = 0.32f, fogX = 0.70f)
                // Rear diffuser fins + carbon wing + twin chrome exhaust tips
                b.addBox(0f, 0.28f, hl + 0.03f, spec.width * 0.86f, 0.15f, 0.10f, darkR, darkG, darkB)
                b.addBox(-0.24f, 0.24f, hl + 0.07f, 0.04f, 0.10f, 0.08f, trimR, trimG, trimB)
                b.addBox(0f, 0.24f, hl + 0.07f, 0.04f, 0.10f, 0.08f, trimR, trimG, trimB)
                b.addBox(0.24f, 0.24f, hl + 0.07f, 0.04f, 0.10f, 0.08f, trimR, trimG, trimB)
                b.addBox(0f, 1.00f, hl - 0.12f, spec.width * 0.90f, 0.055f, 0.20f, darkR, darkG, darkB)
                b.addBox(-0.58f, 0.94f, hl - 0.12f, 0.055f, 0.11f, 0.12f, darkR, darkG, darkB)
                b.addBox(0.58f, 0.94f, hl - 0.12f, 0.055f, 0.11f, 0.12f, darkR, darkG, darkB)
                b.addCylinderZ(-0.52f, 0.25f, hl + 0.08f, 0.062f, 0.16f, 12, chromeR, chromeG, chromeB)
                b.addCylinderZ(0.52f, 0.25f, hl + 0.08f, 0.062f, 0.16f, 12, chromeR, chromeG, chromeB)
                addDetailedTaillights(b, br, hl + 0.018f, 0.72f, 0.62f, 0.46f, 0.12f, ledBar = true)
                addDoorDetails(b, hw, 0.76f, -0.26f, 0.60f, chromeR, chromeG, chromeB, isTwoDoor = false)
            }

            CarBodyType.NEYSAAN_PICKUP -> {
                wheelRadius = 0.38f; wheelFrontZ = -1.42f; wheelRearZ = 1.46f
                val blueR = 0.06f; val blueG = 0.30f; val blueB = 0.78f
                b.addBox(0f, 0.66f, -1.25f, spec.width, 0.68f, 2.02f, blueR, blueG, blueB)
                val cab = listOf(
                    Slice(-1.12f, 0.98f, 1.06f, hw * 0.94f, hw * 0.90f),
                    Slice(-0.88f, 0.98f, 1.72f, hw * 0.94f, hw * 0.86f),
                    Slice(-0.10f, 0.98f, 1.72f, hw * 0.94f, hw * 0.86f),
                )
                loftChain(b, cab, blueR, blueG, blueB)
                addSculptedWindows(b, -1.12f, -0.88f, -0.14f, -0.10f, 1.04f, 1.64f, hw * 0.95f, hw * 0.87f, winR, winG, winB, chromeTrim = false)
                // Steel cargo bed with iconic white/chrome rails
                b.addBox(0f, 0.64f, 1.05f, spec.width * 1.02f, 0.56f, 2.52f, blueR * 0.9f, blueG * 0.9f, blueB * 0.9f)
                b.addBox(0f, 0.96f, 1.05f, spec.width * 0.94f, 0.12f, 2.38f, 0.24f, 0.25f, 0.27f)
                b.addBox(-hw, 1.20f, 1.05f, 0.06f, 0.38f, 2.45f, 0.86f, 0.88f, 0.92f)
                b.addBox(hw, 1.20f, 1.05f, 0.06f, 0.38f, 2.45f, 0.86f, 0.88f, 0.92f)
                b.addBox(0f, 1.34f, -0.15f, spec.width, 0.08f, 0.06f, 0.86f, 0.88f, 0.92f)
                addDetailedHeadlights(b, -2.26f, 0.64f, 0.62f, 0.28f, 0.16f, drl = false, fogY = 0.40f, fogX = 0.64f)
                addDetailedTaillights(b, br, 2.32f, 0.54f, 0.64f, 0.26f, 0.14f, ledBar = false)
            }
        }

        // Recessed dark wheel arches positioned cleanly INSIDE the fender (never covering the wheel face!)
        val archPositions = listOf(wheelFrontZ, wheelRearZ)
        for (az in archPositions) {
            b.addBox(-hw + wheelWidth + 0.02f, wheelRadius * 0.90f, az, 0.16f, wheelRadius * 1.44f, wheelRadius * 2.08f, darkR, darkG, darkB)
            b.addBox(hw - wheelWidth - 0.02f, wheelRadius * 0.90f, az, 0.16f, wheelRadius * 1.44f, wheelRadius * 2.08f, darkR, darkG, darkB)
        }

        // Lower dark rocker skirts for grounded aggressive stance
        if (spec.bodyType != CarBodyType.NEYSAAN_PICKUP) {
            b.addBox(-hw + 0.01f, 0.22f, 0f, 0.08f, 0.07f, (wheelRearZ - wheelFrontZ) * 0.62f, darkR, darkG, darkB)
            b.addBox(hw - 0.01f, 0.22f, 0f, 0.08f, 0.07f, (wheelRearZ - wheelFrontZ) * 0.62f, darkR, darkG, darkB)

            // Sculpted side wing mirrors with dark mounting arms
            val mr = if (isPlayer) r * 0.96f else darkR
            val mg = if (isPlayer) g * 0.96f else darkG
            val mb = if (isPlayer) bl * 0.96f else darkB
            val mY = beltTopY + 0.06f
            b.addBox(-hw - 0.07f, mY - 0.02f, -0.60f, 0.14f, 0.045f, 0.08f, darkR, darkG, darkB)
            b.addBox(-hw - 0.14f, mY + 0.01f, -0.62f, 0.17f, 0.10f, 0.13f, mr, mg, mb)
            b.addBox(hw + 0.07f, mY - 0.02f, -0.60f, 0.14f, 0.045f, 0.08f, darkR, darkG, darkB)
            b.addBox(hw + 0.14f, mY + 0.01f, -0.62f, 0.17f, 0.10f, 0.13f, mr, mg, mb)

            // Authentic Iranian license plates front & rear
            b.addBox(0f, 0.44f, -hl - 0.075f, 0.56f, 0.115f, 0.03f, 0.96f, 0.96f, 0.96f, 0.14f)
            b.addBox(-0.245f, 0.44f, -hl - 0.08f, 0.065f, 0.115f, 0.03f, 0.08f, 0.30f, 0.80f, 0.12f)
            b.addBox(0f, 0.50f, hl + 0.06f, 0.56f, 0.115f, 0.03f, 0.96f, 0.96f, 0.96f, 0.18f)
            b.addBox(-0.245f, 0.50f, hl + 0.065f, 0.065f, 0.115f, 0.03f, 0.08f, 0.30f, 0.80f, 0.14f)
        }

        // True round 28-segment beveled rubber tire + machined outer rim lip + recessed brake rotor + radial alloy spokes!
        val wm = MeshBuilder()
        val rimOuterR = wheelRadius * 0.67f
        val rimLipInnerR = rimOuterR * 0.87f
        // Hollow beveled tire ring
        wm.addTireRingX(0f, rimOuterR, wheelRadius, wheelWidth, 28, 0.07f, 0.075f, 0.085f)
        // Dark inner wheel barrel backing
        wm.addCylinderX(0f, 0f, 0f, rimOuterR * 0.98f, wheelWidth * 0.72f, 24, 0.08f, 0.09f, 0.11f)
        // Bright machined outer rim lip ring
        wm.addTireRingX(0f, rimLipInnerR, rimOuterR * 1.01f, wheelWidth * 0.98f, 24, rim.r * 0.95f, rim.g * 0.95f, rim.b * 0.95f)
        // Brushed steel brake rotor disc inside wheel
        wm.addCylinderX(0f, 0f, 0f, rimLipInnerR * 0.78f, wheelWidth * 0.78f, 20, 0.62f, 0.66f, 0.72f)
        // Red sport brake caliper behind spokes
        wm.addBox(wheelWidth * 0.32f, rimLipInnerR * 0.34f, rimLipInnerR * 0.34f, 0.06f, rimLipInnerR * 0.34f, rimLipInnerR * 0.24f, 0.94f, 0.12f, 0.16f)
        wm.addBox(-wheelWidth * 0.32f, rimLipInnerR * 0.34f, rimLipInnerR * 0.34f, 0.06f, rimLipInnerR * 0.34f, rimLipInnerR * 0.24f, 0.94f, 0.12f, 0.16f)
        // True rotated radial alloy spokes connecting center hub straight to rim barrel
        val spokeHalfW = if (rim.spokeCount >= 7) 0.015f else 0.020f
        for (s in 0 until rim.spokeCount) {
            val ang = (s.toFloat() / rim.spokeCount) * Math.PI.toFloat() * 2f
            wm.addSpokeBarX(0f, rimLipInnerR * 0.18f, rimLipInnerR * 1.02f, spokeHalfW, wheelWidth * 0.94f, ang, rim.r, rim.g, rim.b)
        }
        // Center hub cap & lug bolt ring
        wm.addCylinderX(0f, 0f, 0f, rimLipInnerR * 0.26f, wheelWidth * 0.98f, 16, rim.r * 0.9f, rim.g * 0.9f, rim.b * 0.9f)
        wm.addCylinderX(0f, 0f, 0f, rimLipInnerR * 0.11f, wheelWidth * 1.02f, 12, 0.14f, 0.16f, 0.20f)

        // Soft wide contact shadow quad underneath the vehicle
        val sm = MeshBuilder()
        val sw = spec.width * 0.62f
        val sl = spec.length * 0.55f
        sm.addQuad(-sw, 0.01f, sl, sw, 0.01f, sl, sw, 0.01f, -sl, -sw, 0.01f, -sl, 0.015f, 0.02f, 0.04f, 0.0f)

        // Wheels positioned cleanly outside body side panels so full round tires & alloy rims shine clearly
        val anchors = listOf(
            WheelAnchor(-hw + 0.02f, wheelRadius, wheelFrontZ, wheelRadius, wheelWidth),
            WheelAnchor(hw - 0.02f, wheelRadius, wheelFrontZ, wheelRadius, wheelWidth),
            WheelAnchor(-hw + 0.02f, wheelRadius, wheelRearZ, wheelRadius, wheelWidth),
            WheelAnchor(hw - 0.02f, wheelRadius, wheelRearZ, wheelRadius, wheelWidth),
        )

        return CarGeometry(
            bodyMesh = b.build(),
            brakeLightMesh = br.build(),
            wheelMesh = wm.build(),
            shadowMesh = sm.build(),
            wheelAnchors = anchors,
            bodyDropOffsetY = -drop,
        )
    }

    private fun loftChain(b: MeshBuilder, slices: List<Slice>, r: Float, g: Float, bl: Float) {
        for (i in 0 until slices.size - 1) {
            val s0 = slices[i]
            val s1 = slices[i + 1]
            b.addLoftBox(
                s0.yBot, s0.yTop, s0.z, s0.hwBot, s0.hwTop,
                s1.yBot, s1.yTop, s1.z, s1.hwBot, s1.hwTop,
                r, g, bl,
                capFront = (i == 0),
                capBack = (i == slices.size - 2),
            )
        }
    }

    private fun addSculptedWindows(
        b: MeshBuilder,
        zFrontBot: Float, zFrontTop: Float,
        zBackTop: Float, zBackBot: Float,
        yBot: Float, yTop: Float,
        hwBot: Float, hwTop: Float,
        r: Float, g: Float, bl: Float,
        chromeTrim: Boolean,
    ) {
        // Front windshield
        b.addQuad(
            hwBot * 0.86f, yBot, zFrontBot,
            -hwBot * 0.86f, yBot, zFrontBot,
            -hwTop * 0.88f, yTop, zFrontTop,
            hwTop * 0.88f, yTop, zFrontTop,
            r, g, bl,
        )
        // Rear glass
        b.addQuad(
            -hwBot * 0.85f, yBot, zBackBot,
            hwBot * 0.85f, yBot, zBackBot,
            hwTop * 0.87f, yTop, zBackTop,
            -hwTop * 0.87f, yTop, zBackTop,
            r, g, bl,
        )
        // Left & right separated side windows with matte black B-pillar divider
        val zMidBot = (zFrontBot + zBackBot) * 0.5f
        val zMidTop = (zFrontTop + zBackTop) * 0.5f
        b.addQuad(
            -hwBot - 0.006f, yBot, zFrontBot + 0.14f,
            -hwBot - 0.006f, yBot, zMidBot - 0.05f,
            -hwTop - 0.006f, yTop, zMidTop - 0.05f,
            -hwTop - 0.006f, yTop, zFrontTop + 0.08f,
            r * 0.92f, g * 0.92f, bl * 0.92f,
        )
        b.addQuad(
            -hwBot - 0.006f, yBot, zMidBot + 0.05f,
            -hwBot - 0.006f, yBot, zBackBot - 0.14f,
            -hwTop - 0.006f, yTop, zBackTop - 0.08f,
            -hwTop - 0.006f, yTop, zMidTop + 0.05f,
            r * 0.92f, g * 0.92f, bl * 0.92f,
        )
        b.addQuad(
            hwBot + 0.006f, yBot, zMidBot - 0.05f,
            hwBot + 0.006f, yBot, zFrontBot + 0.14f,
            hwTop + 0.006f, yTop, zFrontTop + 0.08f,
            hwTop + 0.006f, yTop, zMidTop - 0.05f,
            r * 0.92f, g * 0.92f, bl * 0.92f,
        )
        b.addQuad(
            hwBot + 0.006f, yBot, zBackBot - 0.14f,
            hwBot + 0.006f, yBot, zMidBot + 0.05f,
            hwTop + 0.006f, yTop, zMidTop + 0.05f,
            hwTop + 0.006f, yTop, zBackTop - 0.08f,
            r * 0.92f, g * 0.92f, bl * 0.92f,
        )
        if (chromeTrim) {
            b.addBox(-hwBot - 0.01f, yBot, (zFrontBot + zBackBot) * 0.5f, 0.025f, 0.025f, (zBackBot - zFrontBot) * 0.82f, 0.85f, 0.88f, 0.92f)
            b.addBox(hwBot + 0.01f, yBot, (zFrontBot + zBackBot) * 0.5f, 0.025f, 0.025f, (zBackBot - zFrontBot) * 0.82f, 0.85f, 0.88f, 0.92f)
        }
    }

    private fun addDoorDetails(
        b: MeshBuilder,
        hw: Float,
        handleY: Float,
        frontZ: Float,
        rearZ: Float,
        hr: Float, hg: Float, hb: Float,
        isTwoDoor: Boolean,
    ) {
        b.addBox(-hw - 0.016f, handleY, frontZ, 0.03f, 0.042f, 0.16f, hr, hg, hb)
        b.addBox(hw + 0.016f, handleY, frontZ, 0.03f, 0.042f, 0.16f, hr, hg, hb)
        if (!isTwoDoor) {
            b.addBox(-hw - 0.016f, handleY, rearZ, 0.03f, 0.042f, 0.16f, hr, hg, hb)
            b.addBox(hw + 0.016f, handleY, rearZ, 0.03f, 0.042f, 0.16f, hr, hg, hb)
        }
    }

    private fun addDetailedHeadlights(
        b: MeshBuilder,
        z: Float,
        y: Float,
        offsetX: Float,
        w: Float,
        h: Float,
        drl: Boolean,
        fogY: Float,
        fogX: Float,
    ) {
        // Dark projector housing bezel
        b.addBox(-offsetX, y, z + 0.01f, w + 0.03f, h + 0.025f, 0.045f, 0.08f, 0.09f, 0.12f)
        b.addBox(offsetX, y, z + 0.01f, w + 0.03f, h + 0.025f, 0.045f, 0.08f, 0.09f, 0.12f)
        // Bright warm projector lenses
        b.addBox(-offsetX, y, z - 0.008f, w * 0.90f, h * 0.80f, 0.04f, 1.0f, 0.97f, 0.86f, 0.96f)
        b.addBox(offsetX, y, z - 0.008f, w * 0.90f, h * 0.80f, 0.04f, 1.0f, 0.97f, 0.86f, 0.96f)
        if (drl) {
            b.addBox(-offsetX, y - h * 0.48f, z - 0.014f, w * 0.94f, 0.028f, 0.04f, 0.88f, 0.96f, 1.0f, 1.0f)
            b.addBox(offsetX, y - h * 0.48f, z - 0.014f, w * 0.94f, 0.028f, 0.04f, 0.88f, 0.96f, 1.0f, 1.0f)
        }
        // Lower fog lamps
        b.addBox(-fogX, fogY, z - 0.01f, 0.14f, 0.08f, 0.04f, 1.0f, 0.92f, 0.65f, 0.85f)
        b.addBox(fogX, fogY, z - 0.01f, 0.14f, 0.08f, 0.04f, 1.0f, 0.92f, 0.65f, 0.85f)
    }

    private fun addDetailedTaillights(
        b: MeshBuilder,
        brakeBuilder: MeshBuilder,
        z: Float,
        y: Float,
        offsetX: Float,
        w: Float,
        h: Float,
        ledBar: Boolean,
    ) {
        // Dark housing surround
        b.addBox(-offsetX, y, z - 0.008f, w + 0.03f, h + 0.025f, 0.045f, 0.14f, 0.04f, 0.05f)
        b.addBox(offsetX, y, z - 0.008f, w + 0.03f, h + 0.025f, 0.045f, 0.14f, 0.04f, 0.05f)
        // Red main lamps
        b.addBox(-offsetX, y, z + 0.006f, w * 0.94f, h * 0.86f, 0.04f, 0.85f, 0.07f, 0.10f, 0.68f)
        b.addBox(offsetX, y, z + 0.006f, w * 0.94f, h * 0.86f, 0.04f, 0.85f, 0.07f, 0.10f, 0.68f)
        // Crisp white reverse strip accent
        b.addBox(-offsetX * 0.84f, y - h * 0.22f, z + 0.016f, w * 0.34f, h * 0.24f, 0.03f, 0.96f, 0.96f, 0.98f, 0.35f)
        b.addBox(offsetX * 0.84f, y - h * 0.22f, z + 0.016f, w * 0.34f, h * 0.24f, 0.03f, 0.96f, 0.96f, 0.98f, 0.35f)
        if (ledBar) {
            b.addBox(-offsetX, y + h * 0.18f, z + 0.018f, w * 0.88f, 0.028f, 0.03f, 1.0f, 0.22f, 0.18f, 0.95f)
            b.addBox(offsetX, y + h * 0.18f, z + 0.018f, w * 0.88f, 0.028f, 0.03f, 1.0f, 0.22f, 0.18f, 0.95f)
        }
        // Bright brake overlay when pressing brake pedal
        brakeBuilder.addBox(-offsetX, y, z + 0.022f, w * 0.95f, h * 0.90f, 0.04f, 1.0f, 0.12f, 0.12f, 1.0f)
        brakeBuilder.addBox(offsetX, y, z + 0.022f, w * 0.95f, h * 0.90f, 0.04f, 1.0f, 0.12f, 0.12f, 1.0f)
    }
}
