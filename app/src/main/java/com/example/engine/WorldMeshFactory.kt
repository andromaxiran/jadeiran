package com.example.engine

import com.example.data.IranEnvironment
import kotlin.math.cos
import kotlin.math.sin

object WorldMeshFactory {

    /**
     * Reusable road segment of length [segLen] along Z centered at 0.
     * Highway width is 14.0m (4 lanes of 3.5m each: -5.25, -1.75, +1.75, +5.25).
     */
    const val ROAD_WIDTH = 14.0f
    const val HALF_ROAD = ROAD_WIDTH * 0.5f
    const val SEGMENT_LEN = 40.0f

    fun buildRoadSegment(env: IranEnvironment): GpuMesh {
        val b = MeshBuilder()
        val (rr, rg, rb) = hexToRgb(env.roadHex)
        val (gr, gg, gb) = hexToRgb(env.groundHex)
        val (crA, cgA, cbA) = hexToRgb(env.curbColorAHex)
        val (crB, cgB, cbB) = hexToRgb(env.curbColorBHex)

        val z0 = -SEGMENT_LEN * 0.5f
        val z1 = SEGMENT_LEN * 0.5f

        // Outer terrain ground planes
        b.addQuad(-130f, -0.06f, z1, -HALF_ROAD, -0.06f, z1, -HALF_ROAD, -0.06f, z0, -130f, -0.06f, z0, gr, gg, gb)
        b.addQuad(HALF_ROAD, -0.06f, z1, 130f, -0.06f, z1, 130f, -0.06f, z0, HALF_ROAD, -0.06f, z0, gr, gg, gb)

        // Asphalt surface
        b.addQuad(-HALF_ROAD, 0f, z1, HALF_ROAD, 0f, z1, HALF_ROAD, 0f, z0, -HALF_ROAD, 0f, z0, rr, rg, rb)

        // Alternating colored highway curbs (yellow/black in Tehran, red/white in Chalus, sand/dark in desert)
        val curbStrips = 8
        val stripLen = SEGMENT_LEN / curbStrips
        for (i in 0 until curbStrips) {
            val sz0 = z0 + i * stripLen
            val sz1 = sz0 + stripLen
            val isA = i % 2 == 0
            val r = if (isA) crA else crB
            val g = if (isA) cgA else cgB
            val bl = if (isA) cbA else cbB
            b.addBox(-HALF_ROAD - 0.35f, 0.16f, (sz0 + sz1) * 0.5f, 0.7f, 0.34f, stripLen, r, g, bl)
            b.addBox(HALF_ROAD + 0.35f, 0.16f, (sz0 + sz1) * 0.5f, 0.7f, 0.34f, stripLen, r, g, bl)
        }

        // Solid outer shoulder lines
        b.addQuad(-HALF_ROAD + 0.35f, 0.015f, z1, -HALF_ROAD + 0.55f, 0.015f, z1, -HALF_ROAD + 0.55f, 0.015f, z0, -HALF_ROAD + 0.35f, 0.015f, z0, 0.92f, 0.94f, 0.96f, 0.08f)
        b.addQuad(HALF_ROAD - 0.55f, 0.015f, z1, HALF_ROAD - 0.35f, 0.015f, z1, HALF_ROAD - 0.35f, 0.015f, z0, HALF_ROAD - 0.55f, 0.015f, z0, 0.92f, 0.94f, 0.96f, 0.08f)

        // Dashed lane dividers at -3.5, 0, +3.5
        val laneXs = listOf(-3.5f, 0f, 3.5f)
        for (lx in laneXs) {
            val isCenter = lx == 0f
            val mr = if (isCenter) 0.96f else 0.90f
            val mg = if (isCenter) 0.78f else 0.92f
            val mb = if (isCenter) 0.20f else 0.95f
            for (d in 0 until 4) {
                val dz = z0 + d * 10f + 2.5f
                b.addQuad(lx - 0.09f, 0.015f, dz + 2.4f, lx + 0.09f, 0.015f, dz + 2.4f, lx + 0.09f, 0.015f, dz - 2.4f, lx - 0.09f, 0.015f, dz - 2.4f, mr, mg, mb, 0.08f)
            }
        }

        // Low guardrail posts
        for (i in 0 until 4) {
            val pz = z0 + i * 10f + 5f
            b.addBox(-HALF_ROAD - 0.95f, 0.52f, pz, 0.14f, 0.72f, 0.14f, 0.6f, 0.64f, 0.7f)
            b.addBox(HALF_ROAD + 0.95f, 0.52f, pz, 0.14f, 0.72f, 0.14f, 0.6f, 0.64f, 0.7f)
        }
        b.addBox(-HALF_ROAD - 0.95f, 0.74f, 0f, 0.10f, 0.24f, SEGMENT_LEN, 0.76f, 0.79f, 0.84f)
        b.addBox(HALF_ROAD + 0.95f, 0.74f, 0f, 0.10f, 0.24f, SEGMENT_LEN, 0.76f, 0.79f, 0.84f)

        return b.build()
    }

    /** Towering iconic Tehran Milad Tower silhouette */
    fun buildMiladTower(): GpuMesh {
        val b = MeshBuilder()
        // Base pedestal
        b.addCylinderY(0f, 0f, 0f, 10f, 6.2f, 18f, 8, 0.52f, 0.56f, 0.66f)
        // Main shaft
        b.addCylinderY(0f, 18f, 0f, 5.2f, 3.6f, 96f, 8, 0.62f, 0.66f, 0.75f)
        // Lower sky pod basket
        b.addCylinderY(0f, 106f, 0f, 4.5f, 14f, 14f, 12, 0.45f, 0.52f, 0.66f)
        // Illuminated observation windows ring
        b.addCylinderY(0f, 120f, 0f, 14.5f, 14.5f, 6f, 12, 1.0f, 0.84f, 0.44f, 0.75f)
        // Upper crown dome
        b.addCylinderY(0f, 126f, 0f, 14.2f, 5.5f, 10f, 12, 0.68f, 0.72f, 0.82f)
        // Spire antenna
        b.addCylinderY(0f, 136f, 0f, 2.0f, 0.5f, 42f, 8, 0.82f, 0.85f, 0.92f)
        // Blinking aviation beacon tip
        b.addCylinderY(0f, 178f, 0f, 1.3f, 0.3f, 4f, 6, 1.0f, 0.2f, 0.2f, 1.0f)
        return b.build()
    }

    /** Alborz / Damavand snow-capped mountain peak */
    fun buildMountainPeak(snowy: Boolean, desertDune: Boolean): GpuMesh {
        val b = MeshBuilder()
        if (desertDune) {
            b.addCylinderY(0f, -2f, 0f, 56f, 4f, 20f, 7, 0.85f, 0.58f, 0.28f)
            b.addCylinderY(18f, -2f, -8f, 38f, 2f, 14f, 6, 0.80f, 0.52f, 0.24f)
        } else {
            val baseR = if (snowy) 0.34f else 0.22f
            val baseG = if (snowy) 0.36f else 0.44f
            val baseB = if (snowy) 0.45f else 0.26f
            b.addCylinderY(0f, -2f, 0f, 52f, 16f, 42f, 7, baseR, baseG, baseB)
            if (snowy) {
                b.addCylinderY(0f, 40f, 0f, 16f, 1.2f, 24f, 7, 0.92f, 0.95f, 1.0f)
            } else {
                b.addCylinderY(0f, 40f, 0f, 16f, 3.0f, 20f, 7, 0.28f, 0.50f, 0.30f)
            }
        }
        return b.build()
    }

    /** Side-road Iranian highway props (light poles, trees, apartment towers, badgirs, palms) */
    fun buildSidePropBlock(env: IranEnvironment): GpuMesh {
        val b = MeshBuilder()
        when (env) {
            IranEnvironment.TEHRAN_HEMMAT -> {
                // Street lamp pole on left and right
                addLampPost(b, -HALF_ROAD - 1.4f, 0f, 1f)
                addLampPost(b, HALF_ROAD + 1.4f, 0f, -1f)
                // Tehran apartment skyline blocks (left & right)
                addApartmentBuilding(b, -26f, -6f, 10f, 28f, 10f, 0.30f, 0.33f, 0.42f, true)
                addApartmentBuilding(b, -34f, 10f, 12f, 36f, 12f, 0.24f, 0.28f, 0.38f, true)
                addApartmentBuilding(b, 27f, 4f, 11f, 32f, 11f, 0.28f, 0.31f, 0.40f, true)
                addApartmentBuilding(b, 38f, -12f, 13f, 24f, 11f, 0.34f, 0.34f, 0.42f, true)
                // Highway cypress trees
                addCypressTree(b, -12.5f, 2f, 1.0f)
                addCypressTree(b, 12.5f, -8f, 0.95f)
            }

            IranEnvironment.CHALUS_ROAD -> {
                addCypressTree(b, -11.5f, -8f, 1.25f)
                addCypressTree(b, -14.5f, 6f, 1.45f)
                addCypressTree(b, -20.0f, 0f, 1.7f)
                addCypressTree(b, 11.8f, -4f, 1.3f)
                addCypressTree(b, 15.2f, 10f, 1.55f)
                addCypressTree(b, 21.0f, -9f, 1.6f)
                // Rocky cliffs flanking the mountain road
                b.addCylinderY(-30f, -2f, 0f, 16f, 7f, 18f, 6, 0.42f, 0.40f, 0.36f)
                b.addCylinderY(32f, -2f, -6f, 18f, 6f, 22f, 6, 0.38f, 0.39f, 0.35f)
            }

            IranEnvironment.MARANJAB_DESERT -> {
                addLampPost(b, -HALF_ROAD - 1.4f, 0f, 1f)
                // Traditional Persian mud-brick windcatcher (بادگیر)
                addBadgir(b, -22f, -4f)
                addBadgir(b, 26f, 9f)
                // Oasis palm trees
                addPalmTree(b, -13f, 7f)
                addPalmTree(b, 13.5f, -8f)
                addPalmTree(b, 18f, 12f)
            }
        }
        return b.build()
    }

    /** Overhead Iranian highway steel gantry with green directional signboards */
    fun buildHighwayGantry(): GpuMesh {
        val b = MeshBuilder()
        val span = ROAD_WIDTH + 4.4f
        val h = 7.4f
        b.addBox(-span * 0.5f, h * 0.5f, 0f, 0.55f, h, 0.55f, 0.62f, 0.66f, 0.72f)
        b.addBox(span * 0.5f, h * 0.5f, 0f, 0.55f, h, 0.55f, 0.62f, 0.66f, 0.72f)
        b.addBox(0f, h - 0.35f, 0f, span, 0.45f, 0.45f, 0.65f, 0.70f, 0.76f)
        // Green Iranian highway overhead signboards
        b.addBox(-3.6f, h - 0.25f, 0.32f, 5.2f, 2.0f, 0.14f, 0.04f, 0.46f, 0.28f, 0.22f)
        b.addBox(3.6f, h - 0.25f, 0.32f, 5.2f, 2.0f, 0.14f, 0.04f, 0.46f, 0.28f, 0.22f)
        // White frame trim on signs
        b.addBox(-3.6f, h - 1.25f, 0.36f, 5.3f, 0.12f, 0.14f, 0.95f, 0.95f, 0.95f, 0.3f)
        b.addBox(3.6f, h - 1.25f, 0.36f, 5.3f, 0.12f, 0.14f, 0.95f, 0.95f, 0.95f, 0.3f)
        return b.build()
    }

    /** Collectible spinning gold coin */
    fun buildCoin(): GpuMesh {
        val b = MeshBuilder()
        b.addCylinderX(0f, 0f, 0f, 0.62f, 0.18f, 14, 1.0f, 0.78f, 0.10f, 1.0f, 0.88f, 0.28f, 0.55f)
        return b.build()
    }

    /** Collectible nitro canister */
    fun buildNitroCan(): GpuMesh {
        val b = MeshBuilder()
        b.addCylinderY(0f, -0.55f, 0f, 0.34f, 0.34f, 0.95f, 10, 0.02f, 0.82f, 0.96f, 0.6f)
        b.addCylinderY(0f, 0.40f, 0f, 0.34f, 0.12f, 0.26f, 10, 0.95f, 0.98f, 1.0f, 0.4f)
        return b.build()
    }

    /** Garage showroom circular turntable platform (top surface flush at y = 0) */
    fun buildTurntable(): GpuMesh {
        val b = MeshBuilder()
        b.addCylinderY(0f, -0.26f, 0f, 4.45f, 4.25f, 0.24f, 36, 0.12f, 0.16f, 0.24f)
        // Turquoise neon rim accent ring flush with top edge
        b.addCylinderY(0f, -0.04f, 0f, 4.28f, 4.28f, 0.044f, 36, 0.0f, 0.78f, 0.68f, 0.85f)
        // Inner dark glossy stage surface flush at y = 0.0
        b.addCylinderY(0f, -0.04f, 0f, 4.08f, 4.08f, 0.04f, 36, 0.13f, 0.17f, 0.25f)
        return b.build()
    }

    /** Exhaust nitro flame cone */
    fun buildNitroFlame(): GpuMesh {
        val b = MeshBuilder()
        b.addCylinderY(0f, 0f, 0f, 0.16f, 0.02f, 1.3f, 8, 0.18f, 0.78f, 1.0f, 1.0f)
        return b.build()
    }

    private fun addLampPost(b: MeshBuilder, x: Float, z: Float, inwardSign: Float) {
        b.addCylinderY(x, 0f, z, 0.14f, 0.09f, 6.8f, 6, 0.48f, 0.52f, 0.58f)
        b.addBox(x + inwardSign * 1.1f, 6.75f, z, 2.2f, 0.12f, 0.12f, 0.52f, 0.56f, 0.62f)
        b.addBox(x + inwardSign * 2.1f, 6.62f, z, 0.55f, 0.16f, 0.34f, 1.0f, 0.78f, 0.36f, 1.0f)
    }

    private fun addApartmentBuilding(
        b: MeshBuilder,
        x: Float, z: Float,
        w: Float, h: Float, d: Float,
        r: Float, g: Float, bl: Float,
        warmWindows: Boolean,
    ) {
        b.addBox(x, h * 0.5f, z, w, h, d, r, g, bl)
        if (warmWindows) {
            val rows = (h / 5.5f).toInt().coerceAtMost(5)
            val faceX = if (x < 0) x + w * 0.5f + 0.08f else x - w * 0.5f - 0.08f
            for (row in 1..rows) {
                val wy = row * 4.5f
                b.addBox(faceX, wy, z - d * 0.22f, 0.12f, 1.4f, 1.6f, 1.0f, 0.80f, 0.42f, 0.85f)
                b.addBox(faceX, wy, z + d * 0.22f, 0.12f, 1.4f, 1.6f, 1.0f, 0.76f, 0.38f, 0.65f)
            }
        }
    }

    private fun addCypressTree(b: MeshBuilder, x: Float, z: Float, scale: Float) {
        b.addCylinderY(x, 0f, z, 0.22f * scale, 0.14f * scale, 2.0f * scale, 6, 0.34f, 0.22f, 0.14f)
        b.addCylinderY(x, 1.6f * scale, z, 1.55f * scale, 0.15f * scale, 5.4f * scale, 7, 0.14f, 0.38f, 0.18f)
    }

    private fun addPalmTree(b: MeshBuilder, x: Float, z: Float) {
        b.addCylinderY(x, 0f, z, 0.32f, 0.20f, 7.0f, 6, 0.48f, 0.33f, 0.18f)
        for (i in 0 until 6) {
            val ang = i * (Math.PI.toFloat() * 2f / 6f)
            val lx = x + cos(ang) * 1.4f
            val lz = z + sin(ang) * 1.4f
            b.addBox(lx, 6.9f, lz, 2.6f, 0.22f, 0.7f, 0.24f, 0.48f, 0.18f)
        }
    }

    private fun addBadgir(b: MeshBuilder, x: Float, z: Float) {
        val mr = 0.76f; val mg = 0.54f; val mb = 0.34f
        // Adobe base hall
        b.addBox(x, 2.8f, z, 10f, 5.6f, 9f, mr, mg, mb)
        // Iconic Yazd/Kerman tall windcatcher chimney
        b.addBox(x, 8.8f, z, 3.6f, 7.6f, 3.2f, mr * 1.05f, mg * 1.05f, mb * 1.02f)
        // Dark vertical vent slits
        b.addBox(x - 0.8f, 10.6f, z + 1.65f, 0.35f, 3.2f, 0.1f, 0.20f, 0.12f, 0.08f)
        b.addBox(x, 10.6f, z + 1.65f, 0.35f, 3.2f, 0.1f, 0.20f, 0.12f, 0.08f)
        b.addBox(x + 0.8f, 10.6f, z + 1.65f, 0.35f, 3.2f, 0.1f, 0.20f, 0.12f, 0.08f)
        // Top mud-brick cornice
        b.addBox(x, 12.8f, z, 4.1f, 0.5f, 3.7f, mr * 0.9f, mg * 0.9f, mb * 0.9f)
    }
}
