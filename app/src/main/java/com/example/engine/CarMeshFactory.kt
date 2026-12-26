package com.example.engine

import com.example.data.CarBodyType
import com.example.data.CarPaint
import com.example.data.CarSpec
import com.example.data.RimStyle

/**
 * High-detail sculpted 3D automotive mesh factory for iconic Iranian cars.
 * Uses smooth-normal 10-point rounded body cross-sections, crowned hoods & roofs,
 * fender arch flares, separated tinted windows with chrome trim, sculpted wing mirrors,
 * distinct Iranian front grilles & taillights per model, rear-facing chrome exhausts,
 * and smooth 28-segment beveled alloy wheels with brake discs & red sport calipers.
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

    private fun sec(
        z: Float,
        yBot: Float,
        yTop: Float,
        hwBot: Float,
        hwTop: Float,
        crown: Float = 0.04f,
        tuck: Float = 0.90f,
    ): MeshBuilder.SculptSection {
        val h = yTop - yBot
        return MeshBuilder.SculptSection(
            z = z,
            yBot = yBot,
            yBelt = yBot + h * 0.44f,
            yShoulder = yBot + h * 0.80f,
            yTop = yTop,
            hwBot = hwBot * tuck,
            hwBelt = hwBot * 1.01f,
            hwShoulder = hwBot * 0.97f,
            hwTop = hwTop,
            crownLift = crown,
        )
    }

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

        val winR = 0.05f; val winG = 0.10f; val winB = 0.16f
        val darkR = 0.07f; val darkG = 0.08f; val darkB = 0.10f
        val trimR = 0.14f; val trimG = 0.16f; val trimB = 0.20f
        val chromeR = 0.86f; val chromeG = 0.89f; val chromeB = 0.94f

        val wheelRadius: Float
        val wheelWidth = 0.23f
        val wheelFrontZ: Float
        val wheelRearZ: Float
        var roofTopY = 1.42f
        var beltTopY = 0.86f

        when (spec.bodyType) {
            CarBodyType.PRIDE_131 -> {
                wheelRadius = 0.295f; wheelFrontZ = -1.24f; wheelRearZ = 1.24f
                beltTopY = 0.83f; roofTopY = 1.38f
                // Classic compact boxy-rounded Pride 131 silhouette
                val body = listOf(
                    sec(-hl, 0.30f, 0.58f, hw * 0.84f, hw * 0.80f, crown = 0.025f, tuck = 0.90f),
                    sec(-hl + 0.18f, 0.24f, 0.70f, hw * 0.96f, hw * 0.90f, crown = 0.03f, tuck = 0.91f),
                    sec(-hl + 0.92f, 0.22f, beltTopY, hw * 0.99f, hw * 0.93f, crown = 0.035f, tuck = 0.92f),
                    sec(0f, 0.22f, beltTopY, hw * 0.99f, hw * 0.93f, crown = 0.02f, tuck = 0.92f),
                    sec(hl - 0.80f, 0.22f, beltTopY + 0.01f, hw * 0.98f, hw * 0.92f, crown = 0.025f, tuck = 0.92f),
                    sec(hl - 0.18f, 0.24f, 0.78f, hw * 0.95f, hw * 0.89f, crown = 0.03f, tuck = 0.91f),
                    sec(hl, 0.31f, 0.72f, hw * 0.86f, hw * 0.82f, crown = 0.02f, tuck = 0.90f),
                )
                b.addSmoothRoundedBodyChain(body, r, g, bl)
                val cabin = listOf(
                    sec(-0.84f, beltTopY - 0.03f, beltTopY + 0.05f, hw * 0.91f, hw * 0.84f, crown = 0.02f, tuck = 0.96f),
                    sec(-0.46f, beltTopY - 0.03f, roofTopY - 0.03f, hw * 0.91f, hw * 0.74f, crown = 0.045f, tuck = 0.96f),
                    sec(0.26f, beltTopY - 0.03f, roofTopY, hw * 0.91f, hw * 0.74f, crown = 0.05f, tuck = 0.96f),
                    sec(0.76f, beltTopY - 0.03f, roofTopY - 0.03f, hw * 0.91f, hw * 0.74f, crown = 0.045f, tuck = 0.96f),
                    sec(1.06f, beltTopY - 0.03f, beltTopY + 0.05f, hw * 0.90f, hw * 0.82f, crown = 0.02f, tuck = 0.96f),
                )
                b.addSmoothRoundedBodyChain(cabin, r, g, bl)
                addSculptedWindows(b, -0.84f, -0.46f, 0.76f, 1.06f, beltTopY + 0.03f, roofTopY - 0.05f, hw * 0.92f, hw * 0.76f, winR, winG, winB, chromeTrim = false)
                // Iconic Pride matte black wrap bumpers & amber corner blinkers
                b.addBox(0f, 0.34f, -hl - 0.04f, spec.width * 0.94f, 0.16f, 0.18f, darkR, darkG, darkB)
                b.addBox(0f, 0.36f, hl + 0.04f, spec.width * 0.94f, 0.16f, 0.18f, darkR, darkG, darkB)
                b.addBox(0f, 0.56f, -hl + 0.01f, 0.70f, 0.14f, 0.06f, darkR, darkG, darkB)
                b.addBox(0f, 0.56f, -hl - 0.02f, 0.66f, 0.025f, 0.04f, chromeR, chromeG, chromeB)
                addDetailedHeadlights(b, -hl + 0.01f, 0.56f, 0.55f, 0.30f, 0.13f, drl = false, fogY = 0.34f, fogX = 0.58f)
                b.addBox(-0.73f, 0.56f, -hl + 0.02f, 0.09f, 0.11f, 0.05f, 1.0f, 0.55f, 0.08f, 0.75f)
                b.addBox(0.73f, 0.56f, -hl + 0.02f, 0.09f, 0.11f, 0.05f, 1.0f, 0.55f, 0.08f, 0.75f)
                addDetailedTaillights(b, br, hl + 0.01f, 0.62f, 0.56f, 0.28f, 0.15f, ledBar = false)
                addDoorDetails(b, hw, 0.70f, -0.35f, 0.48f, trimR, trimG, trimB, isTwoDoor = false)
                b.addCylinderZ(0.38f, 0.24f, hl + 0.06f, 0.042f, 0.14f, 10, chromeR, chromeG, chromeB)
            }

            CarBodyType.PEUGEOT_206 -> {
                wheelRadius = 0.315f; wheelFrontZ = -1.24f; wheelRearZ = 1.24f
                beltTopY = 0.84f; roofTopY = 1.44f
                // Unmistakable rounded teardrop French hatchback Peugeot 206!
                val body = listOf(
                    sec(-hl, 0.28f, 0.49f, hw * 0.78f, hw * 0.74f, crown = 0.05f, tuck = 0.88f),
                    sec(-hl + 0.24f, 0.22f, 0.65f, hw * 0.96f, hw * 0.89f, crown = 0.06f, tuck = 0.89f),
                    sec(-hl + 0.96f, 0.21f, beltTopY, hw * 1.02f, hw * 0.94f, crown = 0.05f, tuck = 0.90f),
                    sec(0.28f, 0.21f, beltTopY + 0.02f, hw * 1.02f, hw * 0.94f, crown = 0.04f, tuck = 0.90f),
                    sec(hl - 0.34f, 0.22f, 0.88f, hw * 0.98f, hw * 0.90f, crown = 0.05f, tuck = 0.89f),
                    sec(hl, 0.30f, 0.78f, hw * 0.86f, hw * 0.80f, crown = 0.04f, tuck = 0.87f),
                )
                b.addSmoothRoundedBodyChain(body, r, g, bl)
                // Fast sloping cab-forward windshield & tall rounded hatchback rear
                val cabin = listOf(
                    sec(-0.92f, beltTopY - 0.03f, beltTopY + 0.05f, hw * 0.91f, hw * 0.83f, crown = 0.04f, tuck = 0.96f),
                    sec(-0.22f, beltTopY - 0.03f, roofTopY, hw * 0.92f, hw * 0.72f, crown = 0.07f, tuck = 0.96f),
                    sec(0.92f, beltTopY - 0.02f, roofTopY - 0.01f, hw * 0.92f, hw * 0.72f, crown = 0.07f, tuck = 0.96f),
                    sec(hl - 0.26f, beltTopY + 0.02f, roofTopY - 0.07f, hw * 0.88f, hw * 0.69f, crown = 0.06f, tuck = 0.95f),
                    sec(hl - 0.04f, 0.80f, 0.92f, hw * 0.84f, hw * 0.78f, crown = 0.04f, tuck = 0.94f),
                )
                b.addSmoothRoundedBodyChain(cabin, r, g, bl)
                addSculptedWindows(b, -0.92f, -0.22f, hl - 0.26f, hl - 0.06f, beltTopY + 0.03f, roofTopY - 0.05f, hw * 0.92f, hw * 0.74f, winR, winG, winB, chromeTrim = false)
                // Signature 206 roof spoiler, hood air scoop & whip antenna
                b.addBox(0f, roofTopY - 0.01f, hl - 0.22f, spec.width * 0.72f, 0.055f, 0.20f, darkR, darkG, darkB)
                b.addBox(0.24f, 0.74f, -hl + 0.78f, 0.26f, 0.03f, 0.22f, darkR, darkG, darkB)
                b.addBox(0f, roofTopY + 0.14f, -0.02f, 0.02f, 0.24f, 0.02f, darkR, darkG, darkB)
                // Wide smiling black Peugeot intake grille + swept cat-eye lamps
                b.addBox(0f, 0.32f, -hl - 0.03f, spec.width * 0.84f, 0.17f, 0.10f, r * 0.92f, g * 0.92f, bl * 0.92f)
                b.addBox(0f, 0.32f, -hl - 0.06f, 1.00f, 0.13f, 0.05f, darkR, darkG, darkB)
                b.addBox(0f, 0.50f, -hl + 0.02f, 0.22f, 0.08f, 0.06f, chromeR, chromeG, chromeB)
                addDetailedHeadlights(b, -hl + 0.04f, 0.54f, 0.56f, 0.38f, 0.13f, drl = true, fogY = 0.31f, fogX = 0.63f)
                // Iconic tall curved vertical 206 rear taillights
                addDetailedTaillights(b, br, hl + 0.01f, 0.69f, 0.62f, 0.24f, 0.26f, ledBar = false)
                addDoorDetails(b, hw, 0.71f, -0.15f, 0.52f, trimR, trimG, trimB, isTwoDoor = false)
                b.addCylinderZ(0.42f, 0.24f, hl + 0.06f, 0.048f, 0.15f, 12, chromeR, chromeG, chromeB)
            }

            CarBodyType.PEUGEOT_405 -> {
                wheelRadius = 0.325f; wheelFrontZ = -1.36f; wheelRearZ = 1.38f
                beltTopY = 0.85f; roofTopY = 1.40f
                // Sleek long-wheelbase classic European sedan 405 GLX
                val body = listOf(
                    sec(-hl, 0.29f, 0.56f, hw * 0.86f, hw * 0.84f, crown = 0.025f, tuck = 0.90f),
                    sec(-hl + 0.24f, 0.23f, 0.70f, hw * 0.97f, hw * 0.93f, crown = 0.03f, tuck = 0.91f),
                    sec(-hl + 1.28f, 0.22f, beltTopY, hw * 1.00f, hw * 0.96f, crown = 0.03f, tuck = 0.91f),
                    sec(0.20f, 0.22f, beltTopY, hw * 1.00f, hw * 0.96f, crown = 0.025f, tuck = 0.91f),
                    sec(hl - 0.86f, 0.22f, beltTopY + 0.01f, hw * 0.99f, hw * 0.95f, crown = 0.03f, tuck = 0.91f),
                    sec(hl - 0.20f, 0.25f, 0.84f, hw * 0.96f, hw * 0.91f, crown = 0.03f, tuck = 0.90f),
                    sec(hl, 0.30f, 0.77f, hw * 0.88f, hw * 0.85f, crown = 0.025f, tuck = 0.89f),
                )
                b.addSmoothRoundedBodyChain(body, r, g, bl)
                val cabin = listOf(
                    sec(-0.82f, beltTopY - 0.03f, beltTopY + 0.05f, hw * 0.92f, hw * 0.85f, crown = 0.025f, tuck = 0.96f),
                    sec(-0.34f, beltTopY - 0.03f, roofTopY, hw * 0.92f, hw * 0.74f, crown = 0.045f, tuck = 0.96f),
                    sec(0.76f, beltTopY - 0.03f, roofTopY, hw * 0.92f, hw * 0.74f, crown = 0.045f, tuck = 0.96f),
                    sec(1.18f, beltTopY - 0.03f, beltTopY + 0.05f, hw * 0.91f, hw * 0.83f, crown = 0.025f, tuck = 0.96f),
                )
                b.addSmoothRoundedBodyChain(cabin, r, g, bl)
                addSculptedWindows(b, -0.82f, -0.34f, 0.76f, 1.18f, beltTopY + 0.03f, roofTopY - 0.05f, hw * 0.93f, hw * 0.76f, winR, winG, winB, chromeTrim = false)
                // Signature 405 thick side molding strips & black bumpers
                b.addBox(-hw - 0.006f, 0.54f, 0f, 0.035f, 0.068f, spec.length * 0.78f, darkR, darkG, darkB)
                b.addBox(hw + 0.006f, 0.54f, 0f, 0.035f, 0.068f, spec.length * 0.78f, darkR, darkG, darkB)
                b.addBox(0f, 0.35f, -hl - 0.04f, spec.width * 0.95f, 0.17f, 0.16f, darkR, darkG, darkB)
                b.addBox(0f, 0.38f, hl + 0.04f, spec.width * 0.95f, 0.17f, 0.16f, darkR, darkG, darkB)
                b.addBox(0f, 0.56f, -hl - 0.01f, 0.78f, 0.15f, 0.05f, darkR, darkG, darkB)
                b.addBox(0f, 0.56f, -hl - 0.025f, 0.76f, 0.028f, 0.04f, chromeR, chromeG, chromeB)
                addDetailedHeadlights(b, -hl - 0.01f, 0.56f, 0.57f, 0.42f, 0.14f, drl = false, fogY = 0.34f, fogX = 0.62f)
                // Signature full-width ribbed 405 taillight strip
                b.addBox(0f, 0.67f, hl + 0.01f, spec.width * 0.90f, 0.18f, 0.05f, 0.38f, 0.04f, 0.06f, 0.25f)
                addDetailedTaillights(b, br, hl + 0.02f, 0.67f, 0.64f, 0.38f, 0.16f, ledBar = false)
                addDoorDetails(b, hw, 0.72f, -0.28f, 0.58f, trimR, trimG, trimB, isTwoDoor = false)
                b.addCylinderZ(0.45f, 0.24f, hl + 0.07f, 0.05f, 0.15f, 12, chromeR, chromeG, chromeB)
            }

            CarBodyType.SAINA_S -> {
                wheelRadius = 0.32f; wheelFrontZ = -1.28f; wheelRearZ = 1.28f
                beltTopY = 0.89f; roofTopY = 1.48f
                // High-beltline modern compact sedan Saina S
                val body = listOf(
                    sec(-hl, 0.30f, 0.59f, hw * 0.84f, hw * 0.80f, crown = 0.045f, tuck = 0.89f),
                    sec(-hl + 0.22f, 0.24f, 0.74f, hw * 0.97f, hw * 0.91f, crown = 0.05f, tuck = 0.90f),
                    sec(-hl + 1.06f, 0.23f, beltTopY, hw * 1.01f, hw * 0.94f, crown = 0.045f, tuck = 0.90f),
                    sec(0.24f, 0.23f, beltTopY + 0.03f, hw * 1.01f, hw * 0.94f, crown = 0.04f, tuck = 0.90f),
                    sec(hl - 0.72f, 0.24f, beltTopY + 0.05f, hw * 1.00f, hw * 0.93f, crown = 0.045f, tuck = 0.90f),
                    sec(hl - 0.18f, 0.27f, 0.91f, hw * 0.96f, hw * 0.89f, crown = 0.04f, tuck = 0.89f),
                    sec(hl, 0.33f, 0.84f, hw * 0.86f, hw * 0.82f, crown = 0.035f, tuck = 0.88f),
                )
                b.addSmoothRoundedBodyChain(body, r, g, bl)
                val cabin = listOf(
                    sec(-0.76f, beltTopY - 0.03f, beltTopY + 0.05f, hw * 0.92f, hw * 0.84f, crown = 0.035f, tuck = 0.96f),
                    sec(-0.28f, beltTopY - 0.03f, roofTopY, hw * 0.92f, hw * 0.73f, crown = 0.065f, tuck = 0.96f),
                    sec(0.68f, beltTopY - 0.02f, roofTopY - 0.01f, hw * 0.91f, hw * 0.73f, crown = 0.065f, tuck = 0.96f),
                    sec(1.14f, beltTopY + 0.01f, beltTopY + 0.08f, hw * 0.90f, hw * 0.82f, crown = 0.035f, tuck = 0.95f),
                )
                b.addSmoothRoundedBodyChain(cabin, r, g, bl)
                addSculptedWindows(b, -0.76f, -0.28f, 0.68f, 1.14f, beltTopY + 0.04f, roofTopY - 0.05f, hw * 0.93f, hw * 0.75f, winR, winG, winB, chromeTrim = true)
                b.addBox(0f, 0.54f, -hl - 0.018f, 0.88f, 0.22f, 0.06f, darkR, darkG, darkB)
                b.addBox(0f, 0.65f, -hl - 0.025f, 0.92f, 0.038f, 0.05f, chromeR, chromeG, chromeB)
                b.addBox(0f, 0.34f, -hl - 0.02f, 0.96f, 0.14f, 0.06f, darkR, darkG, darkB)
                addDetailedHeadlights(b, -hl - 0.01f, 0.61f, 0.61f, 0.35f, 0.13f, drl = true, fogY = 0.35f, fogX = 0.64f)
                addDetailedTaillights(b, br, hl + 0.01f, 0.71f, 0.60f, 0.40f, 0.15f, ledBar = true)
                addDoorDetails(b, hw, 0.76f, -0.24f, 0.54f, chromeR, chromeG, chromeB, isTwoDoor = false)
                b.addCylinderZ(0.45f, 0.25f, hl + 0.06f, 0.05f, 0.15f, 12, chromeR, chromeG, chromeB)
            }

            CarBodyType.SAMAND_LX -> {
                wheelRadius = 0.34f; wheelFrontZ = -1.38f; wheelRearZ = 1.40f
                beltTopY = 0.92f; roofTopY = 1.51f
                // Tall, commanding executive Iranian sedan Samand LX
                val body = listOf(
                    sec(-hl, 0.29f, 0.63f, hw * 0.88f, hw * 0.85f, crown = 0.05f, tuck = 0.90f),
                    sec(-hl + 0.24f, 0.24f, 0.78f, hw * 0.98f, hw * 0.93f, crown = 0.06f, tuck = 0.90f),
                    sec(-hl + 1.24f, 0.23f, beltTopY, hw * 1.02f, hw * 0.96f, crown = 0.05f, tuck = 0.91f),
                    sec(0.24f, 0.23f, beltTopY + 0.03f, hw * 1.02f, hw * 0.96f, crown = 0.045f, tuck = 0.91f),
                    sec(hl - 0.82f, 0.24f, beltTopY + 0.04f, hw * 1.01f, hw * 0.95f, crown = 0.05f, tuck = 0.90f),
                    sec(hl - 0.20f, 0.27f, 0.92f, hw * 0.97f, hw * 0.91f, crown = 0.045f, tuck = 0.89f),
                    sec(hl, 0.32f, 0.85f, hw * 0.89f, hw * 0.84f, crown = 0.035f, tuck = 0.88f),
                )
                b.addSmoothRoundedBodyChain(body, r, g, bl)
                val cabin = listOf(
                    sec(-0.84f, beltTopY - 0.03f, beltTopY + 0.05f, hw * 0.93f, hw * 0.85f, crown = 0.04f, tuck = 0.96f),
                    sec(-0.34f, beltTopY - 0.03f, roofTopY, hw * 0.93f, hw * 0.76f, crown = 0.07f, tuck = 0.96f),
                    sec(0.76f, beltTopY - 0.02f, roofTopY - 0.01f, hw * 0.93f, hw * 0.76f, crown = 0.07f, tuck = 0.96f),
                    sec(1.20f, beltTopY, beltTopY + 0.07f, hw * 0.91f, hw * 0.84f, crown = 0.04f, tuck = 0.95f),
                )
                b.addSmoothRoundedBodyChain(cabin, r, g, bl)
                addSculptedWindows(b, -0.84f, -0.34f, 0.76f, 1.20f, beltTopY + 0.04f, roofTopY - 0.05f, hw * 0.94f, hw * 0.78f, winR, winG, winB, chromeTrim = true)
                // Signature wide Samand chrome multi-bar grille
                b.addBox(0f, 0.57f, -hl - 0.02f, 0.94f, 0.18f, 0.06f, darkR, darkG, darkB)
                b.addBox(0f, 0.60f, -hl - 0.034f, 0.90f, 0.035f, 0.05f, chromeR, chromeG, chromeB)
                b.addBox(0f, 0.53f, -hl - 0.032f, 0.86f, 0.025f, 0.04f, chromeR, chromeG, chromeB)
                addDetailedHeadlights(b, -hl - 0.01f, 0.58f, 0.63f, 0.36f, 0.16f, drl = true, fogY = 0.34f, fogX = 0.66f)
                b.addBox(0f, 0.82f, hl + 0.015f, 0.88f, 0.042f, 0.05f, chromeR, chromeG, chromeB)
                addDetailedTaillights(b, br, hl + 0.015f, 0.69f, 0.64f, 0.40f, 0.18f, ledBar = true)
                addDoorDetails(b, hw, 0.78f, -0.28f, 0.60f, chromeR, chromeG, chromeB, isTwoDoor = false)
                b.addCylinderZ(0.48f, 0.25f, hl + 0.07f, 0.055f, 0.16f, 12, chromeR, chromeG, chromeB)
            }

            CarBodyType.PARS_ELX -> {
                wheelRadius = 0.34f; wheelFrontZ = -1.38f; wheelRearZ = 1.40f
                beltTopY = 0.85f; roofTopY = 1.39f
                // Sleek sporty lowered Pars ELX with rounded aero nose & trunk wing
                val body = listOf(
                    sec(-hl, 0.26f, 0.54f, hw * 0.86f, hw * 0.82f, crown = 0.05f, tuck = 0.88f),
                    sec(-hl + 0.26f, 0.21f, 0.69f, hw * 0.99f, hw * 0.93f, crown = 0.055f, tuck = 0.89f),
                    sec(-hl + 1.28f, 0.21f, beltTopY, hw * 1.03f, hw * 0.95f, crown = 0.045f, tuck = 0.90f),
                    sec(0.24f, 0.21f, beltTopY + 0.02f, hw * 1.02f, hw * 0.95f, crown = 0.04f, tuck = 0.90f),
                    sec(hl - 0.84f, 0.21f, beltTopY + 0.03f, hw * 1.02f, hw * 0.94f, crown = 0.045f, tuck = 0.90f),
                    sec(hl - 0.18f, 0.24f, 0.87f, hw * 0.97f, hw * 0.90f, crown = 0.04f, tuck = 0.89f),
                    sec(hl, 0.28f, 0.81f, hw * 0.88f, hw * 0.84f, crown = 0.035f, tuck = 0.88f),
                )
                b.addSmoothRoundedBodyChain(body, r, g, bl)
                val cabin = listOf(
                    sec(-0.88f, beltTopY - 0.03f, beltTopY + 0.05f, hw * 0.92f, hw * 0.84f, crown = 0.035f, tuck = 0.96f),
                    sec(-0.34f, beltTopY - 0.03f, roofTopY, hw * 0.92f, hw * 0.73f, crown = 0.06f, tuck = 0.96f),
                    sec(0.76f, beltTopY - 0.02f, roofTopY - 0.01f, hw * 0.92f, hw * 0.73f, crown = 0.06f, tuck = 0.96f),
                    sec(1.24f, beltTopY, beltTopY + 0.06f, hw * 0.91f, hw * 0.82f, crown = 0.035f, tuck = 0.95f),
                )
                b.addSmoothRoundedBodyChain(cabin, r, g, bl)
                addSculptedWindows(b, -0.88f, -0.34f, 0.76f, 1.24f, beltTopY + 0.03f, roofTopY - 0.05f, hw * 0.93f, hw * 0.75f, winR, winG, winB, chromeTrim = true)
                // Panoramic sunroof + sculpted ELX trunk wing
                b.addBox(0f, roofTopY + 0.04f, 0.08f, spec.width * 0.56f, 0.025f, 0.76f, winR, winG, winB)
                b.addBox(0f, 0.94f, hl - 0.14f, spec.width * 0.90f, 0.05f, 0.16f, r, g, bl)
                b.addBox(-0.56f, 0.88f, hl - 0.14f, 0.06f, 0.09f, 0.10f, darkR, darkG, darkB)
                b.addBox(0.56f, 0.88f, hl - 0.14f, 0.06f, 0.09f, 0.10f, darkR, darkG, darkB)
                // Sport vented bumper + chrome eyebrow grille
                b.addBox(0f, 0.30f, -hl - 0.04f, spec.width * 0.95f, 0.16f, 0.14f, r * 0.92f, g * 0.92f, bl * 0.92f)
                b.addBox(0f, 0.30f, -hl - 0.07f, 1.06f, 0.12f, 0.06f, darkR, darkG, darkB)
                b.addBox(0f, 0.56f, -hl - 0.02f, 0.82f, 0.14f, 0.06f, darkR, darkG, darkB)
                b.addBox(0f, 0.56f, -hl - 0.032f, 0.80f, 0.03f, 0.04f, chromeR, chromeG, chromeB)
                addDetailedHeadlights(b, -hl - 0.01f, 0.56f, 0.62f, 0.40f, 0.13f, drl = true, fogY = 0.31f, fogX = 0.68f)
                addDetailedTaillights(b, br, hl + 0.015f, 0.68f, 0.64f, 0.42f, 0.18f, ledBar = true)
                addDoorDetails(b, hw, 0.74f, -0.28f, 0.58f, trimR, trimG, trimB, isTwoDoor = false)
                b.addCylinderZ(0.48f, 0.24f, hl + 0.07f, 0.06f, 0.17f, 14, chromeR, chromeG, chromeB)
            }

            CarBodyType.DENA_PLUS -> {
                wheelRadius = 0.35f; wheelFrontZ = -1.40f; wheelRearZ = 1.42f
                beltTopY = 0.90f; roofTopY = 1.42f
                // Muscular widebody fastback sedan Dena Plus Turbo!
                val body = listOf(
                    sec(-hl, 0.26f, 0.58f, hw * 0.86f, hw * 0.81f, crown = 0.06f, tuck = 0.88f),
                    sec(-hl + 0.26f, 0.21f, 0.74f, hw * 1.01f, hw * 0.94f, crown = 0.065f, tuck = 0.89f),
                    sec(-hl + 1.24f, 0.20f, beltTopY, hw * 1.05f, hw * 0.96f, crown = 0.055f, tuck = 0.89f),
                    sec(0.24f, 0.20f, beltTopY + 0.03f, hw * 1.04f, hw * 0.96f, crown = 0.05f, tuck = 0.89f),
                    sec(hl - 0.82f, 0.21f, beltTopY + 0.04f, hw * 1.05f, hw * 0.95f, crown = 0.055f, tuck = 0.89f),
                    sec(hl - 0.18f, 0.25f, 0.92f, hw * 0.98f, hw * 0.90f, crown = 0.05f, tuck = 0.88f),
                    sec(hl, 0.29f, 0.86f, hw * 0.89f, hw * 0.83f, crown = 0.04f, tuck = 0.87f),
                )
                b.addSmoothRoundedBodyChain(body, r, g, bl)
                val cabin = listOf(
                    sec(-0.84f, beltTopY - 0.03f, beltTopY + 0.05f, hw * 0.93f, hw * 0.84f, crown = 0.045f, tuck = 0.96f),
                    sec(-0.28f, beltTopY - 0.03f, roofTopY, hw * 0.93f, hw * 0.73f, crown = 0.075f, tuck = 0.96f),
                    sec(0.76f, beltTopY - 0.01f, roofTopY - 0.03f, hw * 0.92f, hw * 0.72f, crown = 0.07f, tuck = 0.96f),
                    sec(1.36f, beltTopY + 0.01f, beltTopY + 0.08f, hw * 0.89f, hw * 0.80f, crown = 0.045f, tuck = 0.95f),
                )
                b.addSmoothRoundedBodyChain(cabin, r, g, bl)
                addSculptedWindows(b, -0.84f, -0.28f, 0.76f, 1.36f, beltTopY + 0.04f, roofTopY - 0.05f, hw * 0.94f, hw * 0.75f, winR, winG, winB, chromeTrim = true)
                // Panoramic sunroof + shark-fin antenna + hexagonal shark-mouth chrome grille
                b.addBox(0f, roofTopY + 0.045f, 0.14f, spec.width * 0.60f, 0.025f, 0.82f, winR, winG, winB)
                b.addBox(0f, roofTopY + 0.09f, 0.76f, 0.045f, 0.09f, 0.16f, r, g, bl)
                b.addBox(0f, 0.48f, -hl - 0.03f, 1.02f, 0.36f, 0.06f, darkR, darkG, darkB)
                b.addBox(0f, 0.66f, -hl - 0.04f, 1.06f, 0.038f, 0.06f, chromeR, chromeG, chromeB)
                b.addBox(0f, 0.30f, -hl - 0.04f, 0.90f, 0.035f, 0.06f, chromeR, chromeG, chromeB)
                b.addBox(0f, 0.48f, -hl - 0.038f, 0.94f, 0.025f, 0.05f, chromeR, chromeG, chromeB)
                addDetailedHeadlights(b, -hl - 0.015f, 0.63f, 0.68f, 0.40f, 0.11f, drl = true, fogY = 0.32f, fogX = 0.70f)
                // Aggressive diffuser fins, carbon GT wing, and twin chrome exhausts
                b.addBox(0f, 0.28f, hl + 0.03f, spec.width * 0.86f, 0.15f, 0.10f, darkR, darkG, darkB)
                b.addBox(-0.24f, 0.24f, hl + 0.07f, 0.04f, 0.10f, 0.08f, trimR, trimG, trimB)
                b.addBox(0f, 0.24f, hl + 0.07f, 0.04f, 0.10f, 0.08f, trimR, trimG, trimB)
                b.addBox(0.24f, 0.24f, hl + 0.07f, 0.04f, 0.10f, 0.08f, trimR, trimG, trimB)
                b.addBox(0f, 1.02f, hl - 0.12f, spec.width * 0.92f, 0.055f, 0.20f, darkR, darkG, darkB)
                b.addBox(-0.58f, 0.95f, hl - 0.12f, 0.055f, 0.12f, 0.12f, darkR, darkG, darkB)
                b.addBox(0.58f, 0.95f, hl - 0.12f, 0.055f, 0.12f, 0.12f, darkR, darkG, darkB)
                b.addCylinderZ(-0.52f, 0.25f, hl + 0.08f, 0.062f, 0.17f, 14, chromeR, chromeG, chromeB)
                b.addCylinderZ(0.52f, 0.25f, hl + 0.08f, 0.062f, 0.17f, 14, chromeR, chromeG, chromeB)
                addDetailedTaillights(b, br, hl + 0.018f, 0.72f, 0.62f, 0.46f, 0.12f, ledBar = true)
                addDoorDetails(b, hw, 0.76f, -0.26f, 0.60f, chromeR, chromeG, chromeB, isTwoDoor = false)
            }

            CarBodyType.NEYSAAN_PICKUP -> {
                wheelRadius = 0.38f; wheelFrontZ = -1.42f; wheelRearZ = 1.46f
                val blueR = 0.05f; val blueG = 0.29f; val blueB = 0.80f
                val frontBody = listOf(
                    sec(-2.26f, 0.36f, 0.92f, hw * 0.90f, hw * 0.86f, crown = 0.04f, tuck = 0.92f),
                    sec(-1.80f, 0.32f, 1.02f, hw * 0.98f, hw * 0.92f, crown = 0.05f, tuck = 0.93f),
                    sec(-0.22f, 0.32f, 1.04f, hw * 0.98f, hw * 0.92f, crown = 0.04f, tuck = 0.93f),
                )
                b.addSmoothRoundedBodyChain(frontBody, blueR, blueG, blueB)
                val cab = listOf(
                    sec(-1.14f, 0.98f, 1.06f, hw * 0.93f, hw * 0.88f, crown = 0.03f, tuck = 0.96f),
                    sec(-0.88f, 0.98f, 1.72f, hw * 0.93f, hw * 0.84f, crown = 0.06f, tuck = 0.96f),
                    sec(-0.12f, 0.98f, 1.72f, hw * 0.93f, hw * 0.84f, crown = 0.06f, tuck = 0.96f),
                )
                b.addSmoothRoundedBodyChain(cab, blueR, blueG, blueB)
                addSculptedWindows(b, -1.14f, -0.88f, -0.14f, -0.12f, 1.04f, 1.64f, hw * 0.94f, hw * 0.86f, winR, winG, winB, chromeTrim = false)
                // Classic steel cargo bed & iconic tall white/silver tubular cage rails (باربند نیسان)
                b.addBox(0f, 0.64f, 1.05f, spec.width * 1.02f, 0.56f, 2.52f, blueR * 0.92f, blueG * 0.92f, blueB * 0.92f)
                b.addBox(0f, 0.96f, 1.05f, spec.width * 0.94f, 0.12f, 2.38f, 0.24f, 0.25f, 0.27f)
                b.addBox(-hw, 1.24f, 1.05f, 0.06f, 0.44f, 2.45f, 0.88f, 0.90f, 0.94f)
                b.addBox(hw, 1.24f, 1.05f, 0.06f, 0.44f, 2.45f, 0.88f, 0.90f, 0.94f)
                b.addBox(0f, 1.40f, -0.15f, spec.width, 0.08f, 0.06f, 0.88f, 0.90f, 0.94f)
                addDetailedHeadlights(b, -2.28f, 0.64f, 0.62f, 0.28f, 0.16f, drl = false, fogY = 0.40f, fogX = 0.64f)
                addDetailedTaillights(b, br, 2.32f, 0.54f, 0.64f, 0.26f, 0.14f, ledBar = false)
            }
        }

        // Recessed dark wheel arches positioned cleanly INSIDE the fender (never covering the wheel face!)
        val archPositions = listOf(wheelFrontZ, wheelRearZ)
        for (az in archPositions) {
            b.addBox(-hw + wheelWidth + 0.02f, wheelRadius * 0.90f, az, 0.16f, wheelRadius * 1.44f, wheelRadius * 2.08f, darkR, darkG, darkB)
            b.addBox(hw - wheelWidth - 0.02f, wheelRadius * 0.90f, az, 0.16f, wheelRadius * 1.44f, wheelRadius * 2.08f, darkR, darkG, darkB)
            // Subtle body-colored flared eyebrow arch lip over each wheel for sporty stance!
            if (spec.bodyType != CarBodyType.NEYSAAN_PICKUP) {
                b.addBox(-hw - 0.01f, wheelRadius * 1.98f, az, 0.09f, 0.055f, wheelRadius * 2.05f, r * 1.05f, g * 1.05f, bl * 1.05f)
                b.addBox(hw + 0.01f, wheelRadius * 1.98f, az, 0.09f, 0.055f, wheelRadius * 2.05f, r * 1.05f, g * 1.05f, bl * 1.05f)
            }
        }

        // Lower dark rocker skirts + wing mirrors + authentic Iranian license plates
        if (spec.bodyType != CarBodyType.NEYSAAN_PICKUP) {
            b.addBox(-hw + 0.01f, 0.22f, 0f, 0.08f, 0.07f, (wheelRearZ - wheelFrontZ) * 0.62f, darkR, darkG, darkB)
            b.addBox(hw - 0.01f, 0.22f, 0f, 0.08f, 0.07f, (wheelRearZ - wheelFrontZ) * 0.62f, darkR, darkG, darkB)

            val mr = if (isPlayer) r * 0.96f else darkR
            val mg = if (isPlayer) g * 0.96f else darkG
            val mb = if (isPlayer) bl * 0.96f else darkB
            val mY = beltTopY + 0.06f
            // Sculpted side mirror stalks, aerodynamic shells, and reflective glass panes
            b.addBox(-hw - 0.07f, mY - 0.02f, -0.60f, 0.14f, 0.045f, 0.08f, darkR, darkG, darkB)
            b.addBox(-hw - 0.15f, mY + 0.01f, -0.62f, 0.18f, 0.105f, 0.14f, mr, mg, mb)
            b.addBox(-hw - 0.15f, mY + 0.01f, -0.548f, 0.14f, 0.08f, 0.018f, 0.56f, 0.72f, 0.88f, 0.16f)
            b.addBox(hw + 0.07f, mY - 0.02f, -0.60f, 0.14f, 0.045f, 0.08f, darkR, darkG, darkB)
            b.addBox(hw + 0.15f, mY + 0.01f, -0.62f, 0.18f, 0.105f, 0.14f, mr, mg, mb)
            b.addBox(hw + 0.15f, mY + 0.01f, -0.548f, 0.14f, 0.08f, 0.018f, 0.56f, 0.72f, 0.88f, 0.16f)

            // Recessed Iranian license plate frames (front & rear) with blue IR band
            b.addBox(0f, 0.44f, -hl - 0.068f, 0.60f, 0.14f, 0.03f, darkR, darkG, darkB)
            b.addBox(0f, 0.44f, -hl - 0.078f, 0.56f, 0.115f, 0.025f, 0.96f, 0.96f, 0.96f, 0.14f)
            b.addBox(-0.245f, 0.44f, -hl - 0.084f, 0.065f, 0.115f, 0.025f, 0.08f, 0.30f, 0.80f, 0.12f)
            b.addBox(0f, 0.50f, hl + 0.052f, 0.60f, 0.14f, 0.03f, darkR, darkG, darkB)
            b.addBox(0f, 0.50f, hl + 0.062f, 0.56f, 0.115f, 0.025f, 0.96f, 0.96f, 0.96f, 0.18f)
            b.addBox(-0.245f, 0.50f, hl + 0.068f, 0.065f, 0.115f, 0.025f, 0.08f, 0.30f, 0.80f, 0.14f)

            // Front lower aero splitter lip & rear trunk trim badge
            b.addBox(0f, 0.21f, -hl - 0.055f, spec.width * 0.90f, 0.042f, 0.16f, darkR, darkG, darkB)
            b.addBox(0f, beltTopY - 0.04f, hl + 0.015f, 0.09f, 0.055f, 0.03f, chromeR, chromeG, chromeB)
        }

        // Ultra-smooth 32-segment beveled rubber tire + deep concave alloy rim barrel + rotor + 5 lug nuts + sport calipers
        val wm = MeshBuilder()
        val rimOuterR = wheelRadius * 0.69f
        val rimLipInnerR = rimOuterR * 0.84f
        wm.addTireRingX(0f, rimOuterR, wheelRadius, wheelWidth, 32, 0.065f, 0.07f, 0.08f)
        // Dark inner wheel barrel for realistic deep dish depth
        wm.addCylinderX(0f, 0f, 0f, rimOuterR * 0.98f, wheelWidth * 0.70f, 28, 0.07f, 0.08f, 0.10f)
        // Machined metallic outer lip ring
        wm.addTireRingX(0f, rimLipInnerR, rimOuterR * 1.015f, wheelWidth * 0.98f, 28, rim.r * 0.98f, rim.g * 0.98f, rim.b * 0.98f)
        // Ventilated steel brake disc rotor + darker central hat
        wm.addCylinderX(0f, 0f, 0f, rimLipInnerR * 0.80f, wheelWidth * 0.76f, 24, 0.56f, 0.60f, 0.66f)
        wm.addCylinderX(0f, 0f, 0f, rimLipInnerR * 0.44f, wheelWidth * 0.80f, 20, 0.28f, 0.30f, 0.34f)
        // Bright sport brake calipers (visible between spokes on both sides)
        val calR = if (isPlayer) 0.94f else 0.48f
        val calG = if (isPlayer) 0.14f else 0.50f
        val calB = if (isPlayer) 0.16f else 0.54f
        wm.addBox(wheelWidth * 0.33f, rimLipInnerR * 0.36f, rimLipInnerR * 0.38f, 0.065f, rimLipInnerR * 0.40f, rimLipInnerR * 0.26f, calR, calG, calB)
        wm.addBox(-wheelWidth * 0.33f, rimLipInnerR * 0.36f, rimLipInnerR * 0.38f, 0.065f, rimLipInnerR * 0.40f, rimLipInnerR * 0.26f, calR, calG, calB)
        // Radial alloy spokes with chamfered thickness
        val spokeHalfW = if (rim.spokeCount >= 7) 0.014f else 0.020f
        for (s in 0 until rim.spokeCount) {
            val ang = (s.toFloat() / rim.spokeCount) * Math.PI.toFloat() * 2f
            wm.addSpokeBarX(0f, rimLipInnerR * 0.18f, rimLipInnerR * 1.02f, spokeHalfW, wheelWidth * 0.94f, ang, rim.r, rim.g, rim.b)
        }
        // Center alloy hub + dark emblem cap + 5 chrome lug nuts
        wm.addCylinderX(0f, 0f, 0f, rimLipInnerR * 0.29f, wheelWidth * 0.97f, 18, rim.r * 0.92f, rim.g * 0.92f, rim.b * 0.92f)
        wm.addCylinderX(0f, 0f, 0f, rimLipInnerR * 0.12f, wheelWidth * 1.02f, 14, 0.10f, 0.12f, 0.16f)
        for (n in 0 until 5) {
            val a = n * (Math.PI.toFloat() * 2f / 5f)
            val ly = kotlin.math.cos(a) * rimLipInnerR * 0.20f
            val lz = kotlin.math.sin(a) * rimLipInnerR * 0.20f
            wm.addCylinderX(0f, ly, lz, 0.013f, wheelWidth * 1.00f, 8, chromeR, chromeG, chromeB)
        }

        // Placeholder empty shadow mesh (real alpha-blended soft oval shadows are rendered by GameRenderer!)
        val sm = MeshBuilder()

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

    private fun addSculptedWindows(
        b: MeshBuilder,
        zFrontBot: Float, zFrontTop: Float,
        zBackTop: Float, zBackBot: Float,
        yBot: Float, yTop: Float,
        hwBot: Float, hwTop: Float,
        r: Float, g: Float, bl: Float,
        chromeTrim: Boolean,
    ) {
        // Front windshield with subtle sky-tinted upper sunstrip reflection
        b.addQuad(
            hwBot * 0.84f, yBot, zFrontBot - 0.012f,
            -hwBot * 0.84f, yBot, zFrontBot - 0.012f,
            -hwTop * 0.85f, yTop, zFrontTop - 0.012f,
            hwTop * 0.85f, yTop, zFrontTop - 0.012f,
            r, g, bl,
        )
        // Subtle seat headrests silhouette just behind front glass
        val seatZ = (zFrontTop + zBackTop) * 0.42f
        b.addBox(-0.32f, yBot + (yTop - yBot) * 0.62f, seatZ, 0.24f, 0.14f, 0.09f, 0.10f, 0.11f, 0.14f)
        b.addBox(0.32f, yBot + (yTop - yBot) * 0.62f, seatZ, 0.24f, 0.14f, 0.09f, 0.10f, 0.11f, 0.14f)
        // Rear glass + subtle heater lines strip
        b.addQuad(
            -hwBot * 0.84f, yBot, zBackBot + 0.012f,
            hwBot * 0.84f, yBot, zBackBot + 0.012f,
            hwTop * 0.85f, yTop, zBackTop + 0.012f,
            -hwTop * 0.85f, yTop, zBackTop + 0.012f,
            r, g, bl,
        )
        val zMidBot = (zFrontBot + zBackBot) * 0.5f
        val zMidTop = (zFrontTop + zBackTop) * 0.5f
        // Front & rear side windows separated by gloss-black B-pillar
        b.addQuad(
            -hwBot - 0.012f, yBot, zFrontBot + 0.14f,
            -hwBot - 0.012f, yBot, zMidBot - 0.055f,
            -hwTop - 0.012f, yTop, zMidTop - 0.055f,
            -hwTop - 0.012f, yTop, zFrontTop + 0.08f,
            r * 0.90f, g * 0.92f, bl * 0.96f,
        )
        b.addQuad(
            -hwBot - 0.012f, yBot, zMidBot + 0.055f,
            -hwBot - 0.012f, yBot, zBackBot - 0.14f,
            -hwTop - 0.012f, yTop, zBackTop - 0.08f,
            -hwTop - 0.012f, yTop, zMidTop + 0.055f,
            r * 0.90f, g * 0.92f, bl * 0.96f,
        )
        b.addQuad(
            hwBot + 0.012f, yBot, zMidBot - 0.055f,
            hwBot + 0.012f, yBot, zFrontBot + 0.14f,
            hwTop + 0.012f, yTop, zFrontTop + 0.08f,
            hwTop + 0.012f, yTop, zMidTop - 0.055f,
            r * 0.90f, g * 0.92f, bl * 0.96f,
        )
        b.addQuad(
            hwBot + 0.012f, yBot, zBackBot - 0.14f,
            hwBot + 0.012f, yBot, zMidBot + 0.055f,
            hwTop + 0.012f, yTop, zMidTop + 0.055f,
            hwTop + 0.012f, yTop, zBackTop - 0.08f,
            r * 0.90f, g * 0.92f, bl * 0.96f,
        )
        // Crisp black window gasket surround / B-pillars
        b.addBox(-hwBot - 0.014f, (yBot + yTop) * 0.5f, zMidBot, 0.025f, (yTop - yBot) * 0.88f, 0.085f, 0.05f, 0.06f, 0.08f)
        b.addBox(hwBot + 0.014f, (yBot + yTop) * 0.5f, zMidBot, 0.025f, (yTop - yBot) * 0.88f, 0.085f, 0.05f, 0.06f, 0.08f)
        // Subtle chrome window beltline trim for higher-tier Iranian cars
        if (chromeTrim) {
            b.addBox(-hwBot - 0.018f, yBot, (zFrontBot + zBackBot) * 0.5f, 0.028f, 0.028f, (zBackBot - zFrontBot) * 0.84f, 0.88f, 0.91f, 0.95f)
            b.addBox(hwBot + 0.018f, yBot, (zFrontBot + zBackBot) * 0.5f, 0.028f, 0.028f, (zBackBot - zFrontBot) * 0.84f, 0.88f, 0.91f, 0.95f)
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
        b.addBox(-hw - 0.018f, handleY, frontZ, 0.03f, 0.042f, 0.16f, hr, hg, hb)
        b.addBox(hw + 0.018f, handleY, frontZ, 0.03f, 0.042f, 0.16f, hr, hg, hb)
        if (!isTwoDoor) {
            b.addBox(-hw - 0.018f, handleY, rearZ, 0.03f, 0.042f, 0.16f, hr, hg, hb)
            b.addBox(hw + 0.018f, handleY, rearZ, 0.03f, 0.042f, 0.16f, hr, hg, hb)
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
        // Smoked dark housing bezel
        b.addBox(-offsetX, y, z + 0.01f, w + 0.04f, h + 0.03f, 0.045f, 0.06f, 0.07f, 0.10f)
        b.addBox(offsetX, y, z + 0.01f, w + 0.04f, h + 0.03f, 0.045f, 0.06f, 0.07f, 0.10f)
        // Outer reflector backing
        b.addBox(-offsetX, y, z - 0.005f, w * 0.92f, h * 0.80f, 0.035f, 0.80f, 0.84f, 0.90f, 0.35f)
        b.addBox(offsetX, y, z - 0.005f, w * 0.92f, h * 0.80f, 0.035f, 0.80f, 0.84f, 0.90f, 0.35f)
        // Dual projector lenses per headlight
        b.addCylinderZ(-offsetX - w * 0.20f, y, z - 0.014f, h * 0.30f, 0.035f, 10, 1.0f, 0.98f, 0.88f, 1.0f, 0.98f, 0.88f, 1.0f)
        b.addCylinderZ(-offsetX + w * 0.18f, y, z - 0.014f, h * 0.24f, 0.035f, 10, 0.94f, 0.97f, 1.0f, 0.94f, 0.97f, 1.0f, 0.95f)
        b.addCylinderZ(offsetX - w * 0.18f, y, z - 0.014f, h * 0.24f, 0.035f, 10, 0.94f, 0.97f, 1.0f, 0.94f, 0.97f, 1.0f, 0.95f)
        b.addCylinderZ(offsetX + w * 0.20f, y, z - 0.014f, h * 0.30f, 0.035f, 10, 1.0f, 0.98f, 0.88f, 1.0f, 0.98f, 0.88f, 1.0f)
        if (drl) {
            b.addBox(-offsetX, y - h * 0.48f, z - 0.018f, w * 0.96f, 0.026f, 0.035f, 0.88f, 0.97f, 1.0f, 1.0f)
            b.addBox(offsetX, y - h * 0.48f, z - 0.018f, w * 0.96f, 0.026f, 0.035f, 0.88f, 0.97f, 1.0f, 1.0f)
        }
        // Lower recessed fog lights with dark surrounds
        b.addBox(-fogX, fogY, z + 0.002f, 0.18f, 0.11f, 0.04f, 0.06f, 0.07f, 0.10f)
        b.addBox(fogX, fogY, z + 0.002f, 0.18f, 0.11f, 0.04f, 0.06f, 0.07f, 0.10f)
        b.addBox(-fogX, fogY, z - 0.014f, 0.13f, 0.07f, 0.035f, 1.0f, 0.92f, 0.65f, 0.90f)
        b.addBox(fogX, fogY, z - 0.014f, 0.13f, 0.07f, 0.035f, 1.0f, 0.92f, 0.65f, 0.90f)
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
        b.addBox(-offsetX, y, z - 0.008f, w + 0.03f, h + 0.025f, 0.045f, 0.14f, 0.04f, 0.05f)
        b.addBox(offsetX, y, z - 0.008f, w + 0.03f, h + 0.025f, 0.045f, 0.14f, 0.04f, 0.05f)
        b.addBox(-offsetX, y, z + 0.006f, w * 0.94f, h * 0.86f, 0.04f, 0.85f, 0.07f, 0.10f, 0.68f)
        b.addBox(offsetX, y, z + 0.006f, w * 0.94f, h * 0.86f, 0.04f, 0.85f, 0.07f, 0.10f, 0.68f)
        b.addBox(-offsetX * 0.84f, y - h * 0.22f, z + 0.016f, w * 0.34f, h * 0.24f, 0.03f, 0.96f, 0.96f, 0.98f, 0.35f)
        b.addBox(offsetX * 0.84f, y - h * 0.22f, z + 0.016f, w * 0.34f, h * 0.24f, 0.03f, 0.96f, 0.96f, 0.98f, 0.35f)
        if (ledBar) {
            b.addBox(-offsetX, y + h * 0.18f, z + 0.018f, w * 0.88f, 0.028f, 0.03f, 1.0f, 0.22f, 0.18f, 0.95f)
            b.addBox(offsetX, y + h * 0.18f, z + 0.018f, w * 0.88f, 0.028f, 0.03f, 1.0f, 0.22f, 0.18f, 0.95f)
        }
        brakeBuilder.addBox(-offsetX, y, z + 0.022f, w * 0.95f, h * 0.90f, 0.04f, 1.0f, 0.12f, 0.12f, 1.0f)
        brakeBuilder.addBox(offsetX, y, z + 0.022f, w * 0.95f, h * 0.90f, 0.04f, 1.0f, 0.12f, 0.12f, 1.0f)
    }
}
