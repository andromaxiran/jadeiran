package com.example.engine

import com.example.data.IranEnvironment
import kotlin.math.cos
import kotlin.math.sin

object WorldMeshFactory {

    /**
     * Reusable road segment of length [SEGMENT_LEN] along Z centered at 0.
     * Highway width is 14.0m (4 lanes of 3.5m each: -5.25, -1.75, +1.75, +5.25).
     */
    const val ROAD_WIDTH = 14.0f
    const val HALF_ROAD = ROAD_WIDTH * 0.5f
    const val SEGMENT_LEN = 40.0f

    data class SignPlacement(
        val signId: PersianSignRenderer.SignId,
        val x: Float,
        val y: Float,
        val z: Float,
        val width: Float,
        val height: Float,
        val rotY: Float = 0f,
    )

    data class PedestrianPlacement(
        val x: Float,
        val z: Float,
        val outfitIndex: Int,
        val dirSign: Float, // +1 walking toward +Z, -1 walking toward -Z
        val speed: Float,
        val phase: Float,
    )

    fun buildRoadSegment(env: IranEnvironment): GpuMesh {
        val b = MeshBuilder()
        val (rr, rg, rb) = hexToRgb(env.roadHex)
        val (gr, gg, gb) = hexToRgb(env.groundHex)
        val (crA, cgA, cbA) = hexToRgb(env.curbColorAHex)
        val (crB, cgB, cbB) = hexToRgb(env.curbColorBHex)

        val z0 = -SEGMENT_LEN * 0.5f
        val subdivs = 8 // 5m strips so road bends smoothly over hills & valleys with zero cracks
        val stripLen = SEGMENT_LEN / subdivs

        val sideR = if (env == IranEnvironment.TEHRAN_HEMMAT) 0.44f else 0.72f
        val sideG = if (env == IranEnvironment.TEHRAN_HEMMAT) 0.46f else 0.60f
        val sideB = if (env == IranEnvironment.TEHRAN_HEMMAT) 0.50f else 0.44f
        val laneXs = listOf(-3.5f, 0f, 3.5f)

        for (i in 0 until subdivs) {
            val sz0 = z0 + i * stripLen
            val sz1 = sz0 + stripLen
            val smid = (sz0 + sz1) * 0.5f

            // Outer terrain ground planes
            b.addQuad(-130f, -0.06f, sz1, -HALF_ROAD, -0.06f, sz1, -HALF_ROAD, -0.06f, sz0, -130f, -0.06f, sz0, gr, gg, gb)
            b.addQuad(HALF_ROAD, -0.06f, sz1, 130f, -0.06f, sz1, 130f, -0.06f, sz0, HALF_ROAD, -0.06f, sz0, gr, gg, gb)

            // Asphalt surface strip
            b.addQuad(-HALF_ROAD, 0f, sz1, HALF_ROAD, 0f, sz1, HALF_ROAD, 0f, sz0, -HALF_ROAD, 0f, sz0, rr, rg, rb)

            // Subtle paving band contrast so speed & uphill/downhill curvature read vividly
            if (i % 2 == 0) {
                b.addQuad(-HALF_ROAD + 0.6f, 0.004f, sz1, HALF_ROAD - 0.6f, 0.004f, sz1, HALF_ROAD - 0.6f, 0.004f, sz0, -HALF_ROAD + 0.6f, 0.004f, sz0, rr * 0.94f, rg * 0.94f, rb * 0.95f)
            }

            // Raised tiled sidewalks along both edges in Tehran & desert town oasis
            if (env != IranEnvironment.CHALUS_ROAD) {
                b.addBox(-10.8f, 0.10f, smid, 6.2f, 0.22f, stripLen + 0.02f, sideR, sideG, sideB)
                b.addBox(10.8f, 0.10f, smid, 6.2f, 0.22f, stripLen + 0.02f, sideR, sideG, sideB)
                // Paving seam line between 5m slabs
                b.addQuad(-13.8f, 0.215f, sz0 + 0.08f, -7.8f, 0.215f, sz0 + 0.08f, -7.8f, 0.215f, sz0 - 0.08f, -13.8f, 0.215f, sz0 - 0.08f, sideR * 0.78f, sideG * 0.78f, sideB * 0.78f)
                b.addQuad(7.8f, 0.215f, sz0 + 0.08f, 13.8f, 0.215f, sz0 + 0.08f, 13.8f, 0.215f, sz0 - 0.08f, 7.8f, 0.215f, sz0 - 0.08f, sideR * 0.78f, sideG * 0.78f, sideB * 0.78f)
                // Yellow tactile pedestrian edge strip near curb
                b.addQuad(-8.35f, 0.216f, sz1, -8.10f, 0.216f, sz1, -8.10f, 0.216f, sz0, -8.35f, 0.216f, sz0, 0.90f, 0.72f, 0.16f)
                b.addQuad(8.10f, 0.216f, sz1, 8.35f, 0.216f, sz1, 8.35f, 0.216f, sz0, 8.10f, 0.216f, sz0, 0.90f, 0.72f, 0.16f)
            }

            // Alternating colored highway curbs
            val isA = i % 2 == 0
            val r = if (isA) crA else crB
            val g = if (isA) cgA else cgB
            val bl = if (isA) cbA else cbB
            b.addBox(-HALF_ROAD - 0.35f, 0.16f, smid, 0.7f, 0.34f, stripLen + 0.02f, r, g, bl)
            b.addBox(HALF_ROAD + 0.35f, 0.16f, smid, 0.7f, 0.34f, stripLen + 0.02f, r, g, bl)

            // Solid outer shoulder lines
            b.addQuad(-HALF_ROAD + 0.35f, 0.015f, sz1, -HALF_ROAD + 0.55f, 0.015f, sz1, -HALF_ROAD + 0.55f, 0.015f, sz0, -HALF_ROAD + 0.35f, 0.015f, sz0, 0.92f, 0.94f, 0.96f, 0.08f)
            b.addQuad(HALF_ROAD - 0.55f, 0.015f, sz1, HALF_ROAD - 0.35f, 0.015f, sz1, HALF_ROAD - 0.35f, 0.015f, sz0, HALF_ROAD - 0.55f, 0.015f, sz0, 0.92f, 0.94f, 0.96f, 0.08f)

            // Dashed lane dividers every 10m (one dash in each even strip)
            if (isA) {
                for (lx in laneXs) {
                    val isCenter = lx == 0f
                    val mr = if (isCenter) 0.96f else 0.90f
                    val mg = if (isCenter) 0.78f else 0.92f
                    val mb = if (isCenter) 0.20f else 0.95f
                    b.addQuad(lx - 0.09f, 0.015f, smid + 2.15f, lx + 0.09f, 0.015f, smid + 2.15f, lx + 0.09f, 0.015f, smid - 2.15f, lx - 0.09f, 0.015f, smid - 2.15f, mr, mg, mb, 0.08f)
                }
            }

            // Guardrail subdivided along Chalus mountain road so it curves with hills
            if (env == IranEnvironment.CHALUS_ROAD) {
                if (isA) {
                    b.addBox(-HALF_ROAD - 0.95f, 0.52f, smid, 0.14f, 0.72f, 0.14f, 0.6f, 0.64f, 0.7f)
                    b.addBox(HALF_ROAD + 0.95f, 0.52f, smid, 0.14f, 0.72f, 0.14f, 0.6f, 0.64f, 0.7f)
                }
                b.addBox(-HALF_ROAD - 0.95f, 0.74f, smid, 0.10f, 0.24f, stripLen + 0.02f, 0.76f, 0.79f, 0.84f)
                b.addBox(HALF_ROAD + 0.95f, 0.74f, smid, 0.10f, 0.24f, stripLen + 0.02f, 0.76f, 0.79f, 0.84f)
            }
        }

        return b.build()
    }

    /** Towering iconic Tehran Milad Tower silhouette */
    fun buildMiladTower(): GpuMesh {
        val b = MeshBuilder()
        b.addCylinderY(0f, 0f, 0f, 10f, 6.2f, 18f, 10, 0.52f, 0.56f, 0.66f)
        b.addCylinderY(0f, 18f, 0f, 5.2f, 3.6f, 96f, 10, 0.62f, 0.66f, 0.75f)
        b.addCylinderY(0f, 106f, 0f, 4.5f, 14f, 14f, 14, 0.45f, 0.52f, 0.66f)
        b.addCylinderY(0f, 120f, 0f, 14.5f, 14.5f, 6f, 14, 1.0f, 0.84f, 0.44f, 0.75f)
        b.addCylinderY(0f, 126f, 0f, 14.2f, 5.5f, 10f, 14, 0.68f, 0.72f, 0.82f)
        b.addCylinderY(0f, 136f, 0f, 2.0f, 0.5f, 42f, 10, 0.82f, 0.85f, 0.92f)
        b.addCylinderY(0f, 178f, 0f, 1.3f, 0.3f, 4f, 8, 1.0f, 0.2f, 0.2f, 1.0f)
        return b.build()
    }

    /** Alborz / Damavand snow-capped mountain peak */
    fun buildMountainPeak(snowy: Boolean, desertDune: Boolean): GpuMesh {
        val b = MeshBuilder()
        if (desertDune) {
            b.addCylinderY(0f, -2f, 0f, 56f, 4f, 20f, 8, 0.85f, 0.58f, 0.28f)
            b.addCylinderY(18f, -2f, -8f, 38f, 2f, 14f, 7, 0.80f, 0.52f, 0.24f)
        } else {
            val baseR = if (snowy) 0.34f else 0.22f
            val baseG = if (snowy) 0.36f else 0.44f
            val baseB = if (snowy) 0.45f else 0.26f
            b.addCylinderY(0f, -2f, 0f, 52f, 16f, 42f, 8, baseR, baseG, baseB)
            if (snowy) {
                b.addCylinderY(0f, 40f, 0f, 16f, 1.2f, 24f, 8, 0.92f, 0.95f, 1.0f)
            } else {
                b.addCylinderY(0f, 40f, 0f, 16f, 3.0f, 20f, 8, 0.28f, 0.50f, 0.30f)
            }
        }
        return b.build()
    }

    const val PROP_VARIANTS = 4

    fun segVariant(segmentIdx: Int): Int = ((segmentIdx % PROP_VARIANTS) + PROP_VARIANTS) % PROP_VARIANTS

    /** Side-road Iranian highway props with 4 distinct architectural & shopfront variants */
    fun buildSidePropBlock(env: IranEnvironment, variant: Int = 0): GpuMesh {
        val b = MeshBuilder()
        val v = ((variant % PROP_VARIANTS) + PROP_VARIANTS) % PROP_VARIANTS
        when (env) {
            IranEnvironment.TEHRAN_HEMMAT -> {
                addLampPost(b, -8.35f, -12f, 1f)
                addLampPost(b, 8.35f, 6f, -1f)

                when (v) {
                    0 -> {
                        // Left: میوه فروشی + ایستگاه اتوبوس + نانوایی
                        addShopUnit(b, isLeft = true, z = -11f, awningR = 0.12f, awningG = 0.58f, awningB = 0.28f, wallR = 0.84f, wallG = 0.78f, wallB = 0.68f, hasFruits = true, hasTires = false)
                        addBusStop(b, isLeft = true, z = 1.5f)
                        addShopUnit(b, isLeft = true, z = 12.5f, awningR = 0.76f, awningG = 0.36f, awningB = 0.10f, wallR = 0.76f, wallG = 0.58f, wallB = 0.44f, hasFruits = false, hasTires = false)
                        // Right: سوپرمارکت + کبابی + مکانیکی
                        addShopUnit(b, isLeft = false, z = -12f, awningR = 0.10f, awningG = 0.38f, awningB = 0.78f, wallR = 0.78f, wallG = 0.82f, wallB = 0.86f, hasFruits = false, hasTires = false)
                        addShopUnit(b, isLeft = false, z = 0f, awningR = 0.74f, awningG = 0.14f, awningB = 0.14f, wallR = 0.86f, wallG = 0.74f, wallB = 0.62f, hasFruits = false, hasTires = false)
                        addShopUnit(b, isLeft = false, z = 12.5f, awningR = 0.18f, awningG = 0.22f, awningB = 0.28f, wallR = 0.56f, wallG = 0.58f, wallB = 0.62f, hasFruits = false, hasTires = true)
                        // Varied height & color apartment towers
                        addApartmentBuilding(b, -26f, -9f, 10f, 19f, 10f, 0.72f, 0.54f, 0.40f, true, roofStyle = 1) // Warm brick mid-rise
                        addApartmentBuilding(b, -34f, 10f, 13f, 44f, 12f, 0.28f, 0.42f, 0.54f, true, roofStyle = 2) // Tall glass tower
                        addApartmentBuilding(b, 27f, 5f, 11f, 30f, 11f, 0.76f, 0.70f, 0.58f, true, roofStyle = 0)  // Cream travertine
                        addApartmentBuilding(b, 37f, -12f, 12f, 22f, 11f, 0.46f, 0.44f, 0.48f, true, roofStyle = 1)
                    }
                    1 -> {
                        // Left: نانوایی + کافی‌شاپ (NO fruit stand here so it doesn't repeat!)
                        addShopUnit(b, isLeft = true, z = -11f, awningR = 0.76f, awningG = 0.36f, awningB = 0.10f, wallR = 0.80f, wallG = 0.64f, wallB = 0.48f, hasFruits = false, hasTires = false)
                        addShopUnit(b, isLeft = true, z = 12.5f, awningR = 0.36f, awningG = 0.18f, awningB = 0.08f, wallR = 0.72f, wallG = 0.66f, wallB = 0.58f, hasFruits = false, hasTires = false)
                        // Right: داروخانه + مکانیکی
                        addShopUnit(b, isLeft = false, z = -12f, awningR = 0.06f, awningG = 0.62f, awningB = 0.46f, wallR = 0.88f, wallG = 0.90f, wallB = 0.92f, hasFruits = false, hasTires = false)
                        addShopUnit(b, isLeft = false, z = 12.5f, awningR = 0.18f, awningG = 0.22f, awningB = 0.28f, wallR = 0.60f, wallG = 0.62f, wallB = 0.66f, hasFruits = false, hasTires = true)
                        // Tall terracotta & sage Iranian apartments
                        addApartmentBuilding(b, -28f, -12f, 12f, 36f, 11f, 0.62f, 0.34f, 0.26f, true, roofStyle = 2) // Terracotta brick
                        addApartmentBuilding(b, -25f, 9f, 9f, 14f, 10f, 0.78f, 0.76f, 0.70f, true, roofStyle = 0)    // Low stucco
                        addApartmentBuilding(b, 26f, -6f, 11f, 48f, 12f, 0.24f, 0.32f, 0.44f, true, roofStyle = 2)   // Tall slate skyscraper
                        addApartmentBuilding(b, 33f, 12f, 13f, 26f, 11f, 0.48f, 0.58f, 0.52f, true, roofStyle = 1)   // Muted sage
                    }
                    2 -> {
                        // Left: سوپرمارکت + کبابی
                        addShopUnit(b, isLeft = true, z = -11f, awningR = 0.10f, awningG = 0.38f, awningB = 0.78f, wallR = 0.76f, wallG = 0.80f, wallB = 0.86f, hasFruits = false, hasTires = false)
                        addShopUnit(b, isLeft = true, z = 12.5f, awningR = 0.74f, awningG = 0.14f, awningB = 0.14f, wallR = 0.82f, wallG = 0.72f, wallB = 0.62f, hasFruits = false, hasTires = false)
                        // Right: میوه فروشی + ایستگاه اتوبوس + نانوایی
                        addShopUnit(b, isLeft = false, z = -12f, awningR = 0.12f, awningG = 0.58f, awningB = 0.28f, wallR = 0.86f, wallG = 0.80f, wallB = 0.70f, hasFruits = true, hasTires = false)
                        addBusStop(b, isLeft = false, z = 1.5f)
                        addShopUnit(b, isLeft = false, z = 12.5f, awningR = 0.76f, awningG = 0.36f, awningB = 0.10f, wallR = 0.78f, wallG = 0.62f, wallB = 0.48f, hasFruits = false, hasTires = false)
                        // Warm sandstone + turquoise modern accent towers
                        addApartmentBuilding(b, -27f, -6f, 11f, 34f, 12f, 0.22f, 0.48f, 0.54f, true, roofStyle = 1) // Turquoise glass
                        addApartmentBuilding(b, -36f, 11f, 11f, 20f, 10f, 0.82f, 0.68f, 0.50f, true, roofStyle = 0) // Sandstone
                        addApartmentBuilding(b, 28f, -11f, 12f, 40f, 12f, 0.68f, 0.64f, 0.58f, true, roofStyle = 2) // Warm concrete
                        addApartmentBuilding(b, 26f, 10f, 10f, 17f, 10f, 0.76f, 0.48f, 0.34f, true, roofStyle = 0)  // Ochre mid-rise
                    }
                    else -> {
                        // Left: داروخانه + مکانیکی
                        addShopUnit(b, isLeft = true, z = -11f, awningR = 0.06f, awningG = 0.62f, awningB = 0.46f, wallR = 0.88f, wallG = 0.90f, wallB = 0.92f, hasFruits = false, hasTires = false)
                        addShopUnit(b, isLeft = true, z = 12.5f, awningR = 0.18f, awningG = 0.22f, awningB = 0.28f, wallR = 0.58f, wallG = 0.60f, wallB = 0.64f, hasFruits = false, hasTires = true)
                        // Right: کافی‌شاپ + سوپرمارکت
                        addShopUnit(b, isLeft = false, z = -12f, awningR = 0.36f, awningG = 0.18f, awningB = 0.08f, wallR = 0.76f, wallG = 0.68f, wallB = 0.58f, hasFruits = false, hasTires = false)
                        addShopUnit(b, isLeft = false, z = 12.5f, awningR = 0.10f, awningG = 0.38f, awningB = 0.78f, wallR = 0.78f, wallG = 0.80f, wallB = 0.84f, hasFruits = false, hasTires = false)
                        // Stepped silhouette skyline mix
                        addApartmentBuilding(b, -26f, 0f, 13f, 52f, 13f, 0.26f, 0.30f, 0.40f, true, roofStyle = 2)  // Landmark skyscraper
                        addApartmentBuilding(b, -38f, -13f, 10f, 24f, 10f, 0.74f, 0.64f, 0.54f, true, roofStyle = 1)
                        addApartmentBuilding(b, 27f, -4f, 10f, 16f, 10f, 0.80f, 0.56f, 0.40f, true, roofStyle = 0)  // Terracotta low-rise
                        addApartmentBuilding(b, 35f, 11f, 12f, 33f, 11f, 0.38f, 0.46f, 0.56f, true, roofStyle = 1)  // Cool steel-blue
                    }
                }

                // Speed limit pole on right curb (alternating blocks)
                if (v == 0 || v == 2) {
                    b.addCylinderY(8.6f, 0.20f, -5.5f, 0.06f, 0.055f, 2.3f, 8, 0.72f, 0.75f, 0.80f)
                }
                // Street cypress trees on sidewalk pockets
                addCypressTree(b, -12.6f, if (v % 2 == 0) -2.5f else 2.2f, 0.85f + v * 0.08f)
                addCypressTree(b, 12.6f, if (v % 2 == 0) 6.2f else -5.2f, 0.82f + (3 - v) * 0.07f)
                // Tall roadside sign pole backing for creator / street name billboard
                b.addCylinderY(-11.4f, 0.20f, 17.5f, 0.16f, 0.14f, 4.6f, 8, 0.46f, 0.50f, 0.56f)
            }

            IranEnvironment.CHALUS_ROAD -> {
                addLampPost(b, -8.5f, -4f, 1f)
                addCypressTree(b, -11.5f, -10f, 1.20f + v * 0.10f)
                addCypressTree(b, -14.5f, 6f, 1.40f + (3 - v) * 0.08f)
                addCypressTree(b, -20.0f, 0f, 1.65f)
                addCypressTree(b, 11.8f, -4f, 1.25f)
                addCypressTree(b, 15.2f, 10f, 1.50f)
                addCypressTree(b, 21.0f, -9f, 1.60f)
                when (v) {
                    0 -> addShopUnit(b, isLeft = true, z = -2f, awningR = 0.76f, awningG = 0.14f, awningB = 0.14f, wallR = 0.74f, wallG = 0.68f, wallB = 0.60f, hasFruits = false, hasTires = false)
                    1 -> addShopUnit(b, isLeft = false, z = 4f, awningR = 0.12f, awningG = 0.58f, awningB = 0.28f, wallR = 0.78f, wallG = 0.74f, wallB = 0.66f, hasFruits = true, hasTires = false)
                    2 -> {
                        // Northern Iranian pitched-roof mountain villa
                        addApartmentBuilding(b, -22f, 4f, 9f, 7.5f, 8f, 0.84f, 0.78f, 0.68f, true, roofStyle = 0)
                        b.addCylinderY(-22f, 11.2f, 4f, 7.2f, 0.6f, 3.2f, 4, 0.68f, 0.22f, 0.18f)
                        addShopUnit(b, isLeft = false, z = -5f, awningR = 0.36f, awningG = 0.18f, awningB = 0.08f, wallR = 0.76f, wallG = 0.68f, wallB = 0.58f, hasFruits = false, hasTires = false)
                    }
                    else -> {
                        addApartmentBuilding(b, 23f, -2f, 10f, 8.5f, 9f, 0.76f, 0.66f, 0.54f, true, roofStyle = 0)
                        b.addCylinderY(23f, 12.7f, -2f, 7.8f, 0.6f, 3.4f, 4, 0.22f, 0.42f, 0.32f)
                    }
                }
                // Varied rocky cliffs flanking the mountain road
                val rockH = 15f + v * 5f
                b.addCylinderY(-30f, -2f, 0f, 15f + v * 1.5f, 6f, rockH, 7, 0.40f + v * 0.02f, 0.39f, 0.34f)
                b.addCylinderY(32f, -2f, -6f, 17f, 5.5f, 22f - v * 2.5f, 7, 0.36f, 0.38f + v * 0.015f, 0.33f)
            }

            IranEnvironment.MARANJAB_DESERT -> {
                addLampPost(b, -8.4f, 0f, 1f)
                when (v) {
                    0 -> {
                        addShopUnit(b, isLeft = true, z = -8f, awningR = 0.12f, awningG = 0.58f, awningB = 0.28f, wallR = 0.80f, wallG = 0.62f, wallB = 0.44f, hasFruits = true, hasTires = false)
                        addBusStop(b, isLeft = false, z = 6f)
                        addBadgir(b, -23f, 6f, heightScale = 1.0f)
                    }
                    1 -> {
                        addShopUnit(b, isLeft = false, z = -10f, awningR = 0.36f, awningG = 0.18f, awningB = 0.06f, wallR = 0.78f, wallG = 0.60f, wallB = 0.42f, hasFruits = false, hasTires = false)
                        addBadgir(b, 25f, 8f, heightScale = 1.25f)
                        addDesertDome(b, -24f, -3f, 1.15f)
                    }
                    2 -> {
                        addShopUnit(b, isLeft = true, z = 2f, awningR = 0.76f, awningG = 0.36f, awningB = 0.10f, wallR = 0.82f, wallG = 0.66f, wallB = 0.48f, hasFruits = false, hasTires = false)
                        addDesertDome(b, 23f, -6f, 0.95f)
                        addBadgir(b, -26f, -12f, heightScale = 0.9f)
                    }
                    else -> {
                        addBusStop(b, isLeft = true, z = -4f)
                        addBadgir(b, -24f, 10f, heightScale = 1.35f)
                        addBadgir(b, 26f, -2f, heightScale = 1.05f)
                    }
                }
                // Oasis palm trees varied by block
                addPalmTree(b, -12.6f, if (v % 2 == 0) 9f else -11f)
                addPalmTree(b, 12.8f, if (v % 2 == 0) -3f else 11f)
                addPalmTree(b, 18f, 13f - v * 3f)
                // Creator billboard pole
                b.addCylinderY(-11.4f, 0.20f, 16f, 0.16f, 0.14f, 4.6f, 8, 0.46f, 0.50f, 0.56f)
            }
        }
        return b.build()
    }

    /** Crisp Persian textured signboards mapped strictly to each matching variant */
    fun signPlacements(env: IranEnvironment, segmentIdx: Int): List<SignPlacement> {
        val list = ArrayList<SignPlacement>()
        val v = segVariant(segmentIdx)
        when (env) {
            IranEnvironment.TEHRAN_HEMMAT -> {
                when (v) {
                    0 -> {
                        list.add(SignPlacement(PersianSignRenderer.SignId.SHOP_FRUIT, -10.8f, 3.85f, -8.35f, 3.55f, 1.12f))
                        list.add(SignPlacement(PersianSignRenderer.SignId.BUS_STOP, -9.2f, 2.75f, 4.18f, 1.52f, 1.06f))
                        list.add(SignPlacement(PersianSignRenderer.SignId.SHOP_BAKERY, -10.8f, 3.85f, 15.15f, 3.55f, 1.12f))
                        list.add(SignPlacement(PersianSignRenderer.SignId.SHOP_SUPERMARKET, 10.8f, 3.85f, -9.35f, 3.55f, 1.12f))
                        list.add(SignPlacement(PersianSignRenderer.SignId.SHOP_KABABI, 10.8f, 3.85f, 2.65f, 3.55f, 1.12f))
                        list.add(SignPlacement(PersianSignRenderer.SignId.SHOP_MECHANIC, 10.8f, 3.85f, 15.15f, 3.60f, 1.14f))
                        list.add(SignPlacement(PersianSignRenderer.SignId.STREET_SPEED, 8.6f, 2.75f, -5.36f, 1.25f, 1.25f))
                        list.add(SignPlacement(PersianSignRenderer.SignId.STREET_CREATOR, -11.4f, 5.15f, 17.75f, 4.65f, 1.48f))
                    }
                    1 -> {
                        list.add(SignPlacement(PersianSignRenderer.SignId.SHOP_BAKERY, -10.8f, 3.85f, -8.35f, 3.55f, 1.12f))
                        list.add(SignPlacement(PersianSignRenderer.SignId.SHOP_COFFEE, -10.8f, 3.85f, 15.15f, 3.55f, 1.12f))
                        list.add(SignPlacement(PersianSignRenderer.SignId.SHOP_PHARMACY, 10.8f, 3.85f, -9.35f, 3.55f, 1.12f))
                        list.add(SignPlacement(PersianSignRenderer.SignId.SHOP_MECHANIC, 10.8f, 3.85f, 15.15f, 3.60f, 1.14f))
                        list.add(SignPlacement(PersianSignRenderer.SignId.STREET_HEMMAT, -11.4f, 5.05f, 17.75f, 3.45f, 1.42f))
                    }
                    2 -> {
                        list.add(SignPlacement(PersianSignRenderer.SignId.SHOP_SUPERMARKET, -10.8f, 3.85f, -8.35f, 3.55f, 1.12f))
                        list.add(SignPlacement(PersianSignRenderer.SignId.SHOP_KABABI, -10.8f, 3.85f, 15.15f, 3.55f, 1.12f))
                        list.add(SignPlacement(PersianSignRenderer.SignId.SHOP_FRUIT, 10.8f, 3.85f, -9.35f, 3.55f, 1.12f))
                        list.add(SignPlacement(PersianSignRenderer.SignId.BUS_STOP, 9.2f, 2.75f, 4.18f, 1.52f, 1.06f))
                        list.add(SignPlacement(PersianSignRenderer.SignId.SHOP_BAKERY, 10.8f, 3.85f, 15.15f, 3.55f, 1.12f))
                        list.add(SignPlacement(PersianSignRenderer.SignId.STREET_SPEED, 8.6f, 2.75f, -5.36f, 1.25f, 1.25f))
                        list.add(SignPlacement(PersianSignRenderer.SignId.STREET_CREATOR, -11.4f, 5.15f, 17.75f, 4.65f, 1.48f))
                    }
                    else -> {
                        list.add(SignPlacement(PersianSignRenderer.SignId.SHOP_PHARMACY, -10.8f, 3.85f, -8.35f, 3.55f, 1.12f))
                        list.add(SignPlacement(PersianSignRenderer.SignId.SHOP_MECHANIC, -10.8f, 3.85f, 15.15f, 3.60f, 1.14f))
                        list.add(SignPlacement(PersianSignRenderer.SignId.SHOP_COFFEE, 10.8f, 3.85f, -9.35f, 3.55f, 1.12f))
                        list.add(SignPlacement(PersianSignRenderer.SignId.SHOP_SUPERMARKET, 10.8f, 3.85f, 15.15f, 3.55f, 1.12f))
                        list.add(SignPlacement(PersianSignRenderer.SignId.STREET_HEMMAT, -11.4f, 5.05f, 17.75f, 3.45f, 1.42f))
                    }
                }
            }

            IranEnvironment.CHALUS_ROAD -> {
                when (v) {
                    0 -> list.add(SignPlacement(PersianSignRenderer.SignId.SHOP_KABABI, -10.8f, 3.85f, 0.65f, 3.55f, 1.12f))
                    1 -> list.add(SignPlacement(PersianSignRenderer.SignId.SHOP_FRUIT, 10.8f, 3.85f, 6.65f, 3.55f, 1.12f))
                    2 -> list.add(SignPlacement(PersianSignRenderer.SignId.SHOP_COFFEE, 10.8f, 3.85f, -2.35f, 3.55f, 1.12f))
                    else -> Unit
                }
            }

            IranEnvironment.MARANJAB_DESERT -> {
                when (v) {
                    0 -> {
                        list.add(SignPlacement(PersianSignRenderer.SignId.SHOP_FRUIT, -10.8f, 3.85f, -5.35f, 3.55f, 1.12f))
                        list.add(SignPlacement(PersianSignRenderer.SignId.BUS_STOP, 9.2f, 2.75f, 8.68f, 1.52f, 1.06f))
                        list.add(SignPlacement(PersianSignRenderer.SignId.STREET_CREATOR, -11.4f, 5.15f, 16.25f, 4.65f, 1.48f))
                    }
                    1 -> list.add(SignPlacement(PersianSignRenderer.SignId.SHOP_COFFEE, 10.8f, 3.85f, -7.35f, 3.55f, 1.12f))
                    2 -> list.add(SignPlacement(PersianSignRenderer.SignId.SHOP_BAKERY, -10.8f, 3.85f, 4.65f, 3.55f, 1.12f))
                    else -> {
                        list.add(SignPlacement(PersianSignRenderer.SignId.BUS_STOP, -9.2f, 2.75f, -1.32f, 1.52f, 1.06f))
                        list.add(SignPlacement(PersianSignRenderer.SignId.STREET_CREATOR, -11.4f, 5.15f, 16.25f, 4.65f, 1.48f))
                    }
                }
            }
        }
        return list
    }

    /** Walking pedestrians placed along the left and right sidewalks of each segment */
    fun pedestrianPlacements(env: IranEnvironment): List<PedestrianPlacement> {
        return when (env) {
            IranEnvironment.TEHRAN_HEMMAT -> listOf(
                PedestrianPlacement(-9.4f, -14f, 0, 1f, 1.15f, 0.0f),
                PedestrianPlacement(-10.1f, -3.5f, 1, -1f, 0.95f, 1.6f),
                PedestrianPlacement(-9.3f, 7.5f, 3, 1f, 1.25f, 3.1f),
                PedestrianPlacement(-10.0f, 15.5f, 6, -1f, 1.08f, 4.9f),
                PedestrianPlacement(9.4f, -11f, 2, -1f, 1.10f, 0.8f),
                PedestrianPlacement(10.0f, 1.5f, 4, 1f, 1.05f, 2.4f),
                PedestrianPlacement(9.5f, 10.5f, 5, -1f, 1.20f, 4.2f),
                PedestrianPlacement(10.2f, 17f, 7, 1f, 0.92f, 5.5f),
            )
            IranEnvironment.MARANJAB_DESERT -> listOf(
                PedestrianPlacement(-9.5f, -6f, 1, 1f, 0.95f, 0.5f),
                PedestrianPlacement(-9.8f, 11f, 5, -1f, 1.02f, 3.4f),
                PedestrianPlacement(9.5f, 7f, 3, -1f, 1.0f, 2.1f),
                PedestrianPlacement(9.9f, -10f, 4, 1f, 0.96f, 1.2f),
            )
            IranEnvironment.CHALUS_ROAD -> emptyList()
        }
    }

    /** Overhead Iranian highway steel gantry with green directional signboards */
    fun buildHighwayGantry(): GpuMesh {
        val b = MeshBuilder()
        val span = ROAD_WIDTH + 4.4f
        val h = 7.4f
        b.addBox(-span * 0.5f, h * 0.5f, 0f, 0.55f, h, 0.55f, 0.62f, 0.66f, 0.72f)
        b.addBox(span * 0.5f, h * 0.5f, 0f, 0.55f, h, 0.55f, 0.62f, 0.66f, 0.72f)
        b.addBox(0f, h - 0.35f, 0f, span, 0.45f, 0.45f, 0.65f, 0.70f, 0.76f)
        // Green Iranian highway overhead signboards (backing boxes)
        b.addBox(-3.6f, h - 0.25f, 0.28f, 5.3f, 2.05f, 0.14f, 0.04f, 0.42f, 0.24f, 0.12f)
        b.addBox(3.6f, h - 0.25f, 0.28f, 5.3f, 2.05f, 0.14f, 0.04f, 0.42f, 0.24f, 0.12f)
        return b.build()
    }

    /** Collectible spinning gold coin */
    fun buildCoin(): GpuMesh {
        val b = MeshBuilder()
        b.addCylinderX(0f, 0f, 0f, 0.62f, 0.18f, 18, 1.0f, 0.78f, 0.10f, 1.0f, 0.88f, 0.28f, 0.55f)
        return b.build()
    }

    /** Collectible nitro canister */
    fun buildNitroCan(): GpuMesh {
        val b = MeshBuilder()
        b.addCylinderY(0f, -0.55f, 0f, 0.34f, 0.34f, 0.95f, 12, 0.02f, 0.82f, 0.96f, 0.6f)
        b.addCylinderY(0f, 0.40f, 0f, 0.34f, 0.12f, 0.26f, 12, 0.95f, 0.98f, 1.0f, 0.4f)
        return b.build()
    }

    /** Garage showroom circular turntable platform (top surface flush at y = 0) */
    fun buildTurntable(): GpuMesh {
        val b = MeshBuilder()
        b.addCylinderY(0f, -0.26f, 0f, 4.45f, 4.25f, 0.24f, 36, 0.12f, 0.16f, 0.24f)
        b.addCylinderY(0f, -0.04f, 0f, 4.28f, 4.28f, 0.044f, 36, 0.0f, 0.78f, 0.68f, 0.85f)
        b.addCylinderY(0f, -0.04f, 0f, 4.08f, 4.08f, 0.04f, 36, 0.13f, 0.17f, 0.25f)
        return b.build()
    }

    /**
     * Scenic Bam-e Tehran overlook terrace for the Home screen.
     * Wide asphalt deck at y = 0, stone parapet with warm bollards, lamp posts, cypress trees,
     * and distant warmly-lit Tehran skyline flanking left/right so Milad Tower shines right in the center!
     */
    fun buildHomePlaza(): GpuMesh {
        val b = MeshBuilder()
        // Main paved scenic deck (extends comfortably left/right and forward under camera)
        b.addBox(0f, -0.18f, 1.5f, 52f, 0.36f, 20f, 0.16f, 0.18f, 0.23f)
        // Subtle lighter granite walkway band
        b.addBox(0f, -0.01f, -4.8f, 48f, 0.03f, 3.6f, 0.24f, 0.26f, 0.32f)
        // Glowing turquoise & gold scenic edge accent strip
        b.addBox(0f, 0.008f, -6.55f, 48f, 0.025f, 0.18f, 0.04f, 0.78f, 0.72f, 0.72f)
        b.addBox(0f, 0.008f, 2.75f, 48f, 0.025f, 0.12f, 0.96f, 0.74f, 0.22f, 0.45f)

        // Low parapet stone terrace wall overlooking Tehran skyline
        b.addBox(0f, 0.38f, -7.25f, 48f, 0.76f, 0.55f, 0.30f, 0.32f, 0.38f)
        b.addBox(0f, 0.80f, -7.25f, 48f, 0.10f, 0.68f, 0.42f, 0.44f, 0.50f)

        // Glowing warm terrace bollards along the parapet
        for (bx in listOf(-12f, -8f, -4f, 0f, 4f, 8f, 12f)) {
            b.addBox(bx, 1.04f, -7.25f, 0.30f, 0.42f, 0.30f, 0.20f, 0.22f, 0.28f)
            b.addBox(bx, 1.27f, -7.25f, 0.26f, 0.12f, 0.26f, 1.0f, 0.80f, 0.38f, 0.95f)
        }

        // Flanking warm classic boulevard lamp posts & Iranian cypress trees (leaving Milad Tower unobstructed!)
        addLampPost(b, -6.6f, -5.8f, 1f)
        addLampPost(b, 6.8f, -5.8f, -1f)
        addCypressTree(b, -7.4f, -3.5f, 0.92f)
        addCypressTree(b, -5.4f, -6.2f, 0.78f)
        addCypressTree(b, 7.6f, -3.2f, 0.95f)
        addCypressTree(b, 5.6f, -6.2f, 0.74f)

        // Lower sloping valley floor beyond terrace so there is zero empty void below Milad Tower
        b.addBox(0f, -12f, -68f, 220f, 2f, 124f, 0.11f, 0.13f, 0.18f)

        // Distant Tehran city skyline flanking LEFT & RIGHT of Milad Tower (center corridor open!)
        addApartmentBuilding(b, -38f, -66f, 10f, 24f, 10f, 0.24f, 0.26f, 0.36f, true, roofStyle = 1)
        addApartmentBuilding(b, -26f, -58f, 9f, 17f, 9f, 0.34f, 0.30f, 0.36f, true, roofStyle = 0)
        addApartmentBuilding(b, -17f, -64f, 8f, 13f, 8f, 0.28f, 0.30f, 0.40f, true, roofStyle = 0)
        addApartmentBuilding(b, -46f, -82f, 13f, 31f, 11f, 0.20f, 0.24f, 0.34f, true, roofStyle = 2)
        addApartmentBuilding(b, 18f, -64f, 8f, 14f, 8f, 0.30f, 0.28f, 0.38f, true, roofStyle = 0)
        addApartmentBuilding(b, 28f, -58f, 9f, 20f, 9f, 0.26f, 0.30f, 0.40f, true, roofStyle = 1)
        addApartmentBuilding(b, 40f, -68f, 11f, 27f, 10f, 0.32f, 0.28f, 0.34f, true, roofStyle = 2)
        addApartmentBuilding(b, 52f, -80f, 12f, 22f, 11f, 0.22f, 0.26f, 0.36f, true, roofStyle = 0)

        return b.build()
    }

    /** Exhaust nitro flame cone */
    fun buildNitroFlame(): GpuMesh {
        val b = MeshBuilder()
        b.addCylinderY(0f, 0f, 0f, 0.16f, 0.02f, 1.3f, 10, 0.18f, 0.78f, 1.0f, 1.0f)
        return b.build()
    }

    /** Deep cracked asphalt pothole crater (flat hazard resting on curved road surface) */
    fun buildPotholeMesh(): GpuMesh {
        val b = MeshBuilder()
        // Outer pale cracked concrete/dust halo rim
        b.addCylinderY(0f, 0.012f, 0f, 1.24f, 1.18f, 0.022f, 14, 0.52f, 0.50f, 0.46f)
        // Secondary jagged dark asphalt edge
        b.addCylinderY(0.10f, 0.020f, -0.06f, 0.96f, 0.92f, 0.020f, 12, 0.14f, 0.13f, 0.12f)
        // Deep crater cavity core (pitch-dark brown-black pit)
        b.addCylinderY(-0.04f, 0.028f, 0.04f, 0.72f, 0.68f, 0.018f, 12, 0.03f, 0.028f, 0.026f)
        // Subtle scattered broken gravel chunks around the rim
        b.addBox(-0.98f, 0.055f, 0.46f, 0.22f, 0.08f, 0.18f, 0.44f, 0.42f, 0.40f)
        b.addBox(0.90f, 0.050f, -0.52f, 0.20f, 0.07f, 0.16f, 0.46f, 0.44f, 0.41f)
        b.addBox(0.45f, 0.052f, 0.88f, 0.18f, 0.07f, 0.20f, 0.38f, 0.36f, 0.34f)
        return b.build()
    }

    /** Iranian orange-and-white striped roadwork barricade with cones, flashing beacons & sign backing */
    fun buildRoadworkBarricadeMesh(): GpuMesh {
        val b = MeshBuilder()
        // Steel legs
        b.addBox(-1.05f, 0.62f, 0f, 0.12f, 1.24f, 0.14f, 0.28f, 0.30f, 0.34f)
        b.addBox(1.05f, 0.62f, 0f, 0.12f, 1.24f, 0.14f, 0.28f, 0.30f, 0.34f)
        b.addBox(-1.05f, 0.06f, 0f, 0.20f, 0.10f, 0.75f, 0.22f, 0.24f, 0.28f)
        b.addBox(1.05f, 0.06f, 0f, 0.20f, 0.10f, 0.75f, 0.22f, 0.24f, 0.28f)

        // Striped orange/white top & bottom warning bars
        for (s in -2..2) {
            val isOrange = s % 2 == 0
            val r = if (isOrange) 0.98f else 0.96f
            val g = if (isOrange) 0.40f else 0.96f
            val bl = if (isOrange) 0.04f else 0.96f
            b.addBox(s * 0.44f, 1.00f, 0.05f, 0.44f, 0.28f, 0.10f, r, g, bl, if (isOrange) 0.16f else 0.05f)
            b.addBox(s * 0.44f, 0.52f, 0.05f, 0.44f, 0.24f, 0.10f, r, g, bl, if (isOrange) 0.12f else 0.04f)
        }

        // Steel center pole + backing plate for crisp Persian "تعمیرات خیابان" sign at y = 1.98, z = 0.08
        b.addCylinderY(0f, 1.05f, -0.02f, 0.07f, 0.06f, 1.02f, 8, 0.54f, 0.58f, 0.64f)
        b.addBox(0f, 1.98f, 0.02f, 2.38f, 0.98f, 0.10f, 0.92f, 0.74f, 0.08f, 0.15f)

        // Glowing amber hazard beacons atop barricade posts
        b.addCylinderY(-1.05f, 1.24f, 0f, 0.14f, 0.12f, 0.24f, 10, 1.0f, 0.68f, 0.06f, 0.95f)
        b.addCylinderY(1.05f, 1.24f, 0f, 0.14f, 0.12f, 0.24f, 10, 1.0f, 0.68f, 0.06f, 0.95f)

        // Pair of flanking orange/white reflective traffic cones
        for (cx in listOf(-1.38f, 1.38f)) {
            b.addBox(cx, 0.04f, 0.58f, 0.48f, 0.08f, 0.48f, 0.14f, 0.14f, 0.16f)
            b.addCylinderY(cx, 0.08f, 0.58f, 0.20f, 0.12f, 0.30f, 12, 0.98f, 0.36f, 0.04f, 0.14f)
            b.addCylinderY(cx, 0.38f, 0.58f, 0.12f, 0.085f, 0.16f, 12, 0.96f, 0.96f, 0.98f, 0.22f)
            b.addCylinderY(cx, 0.54f, 0.58f, 0.085f, 0.035f, 0.24f, 12, 0.98f, 0.36f, 0.04f, 0.14f)
        }
        return b.build()
    }

    /** Crisp white Iranian zebra crosswalk stripes across the 4-lane highway */
    fun buildCrosswalkMesh(): GpuMesh {
        val b = MeshBuilder()
        var x = -HALF_ROAD + 1.0f
        while (x <= HALF_ROAD - 1.0f) {
            b.addQuad(x - 0.34f, 0.022f, 1.65f, x + 0.34f, 0.022f, 1.65f, x + 0.34f, 0.022f, -1.65f, x - 0.34f, 0.022f, -1.65f, 0.94f, 0.95f, 0.96f, 0.12f)
            x += 1.38f
        }
        return b.build()
    }

    /** Authentic Iranian storefront unit with glowing display window, striped awning, sign mount, fruits/tires */
    private fun addShopUnit(
        b: MeshBuilder,
        isLeft: Boolean,
        z: Float,
        awningR: Float, awningG: Float, awningB: Float,
        wallR: Float, wallG: Float, wallB: Float,
        hasFruits: Boolean,
        hasTires: Boolean,
    ) {
        val cx = if (isLeft) -16.2f else 16.2f
        val frontX = if (isLeft) -13.1f else 13.1f
        val outSign = if (isLeft) 1f else -1f

        // Building shell (shop ground floor + upper story)
        b.addBox(cx, 2.4f, z, 6.2f, 4.4f, 6.8f, wallR, wallG, wallB)
        b.addBox(cx, 4.7f, z, 6.4f, 0.3f, 7.0f, wallR * 0.78f, wallG * 0.78f, wallB * 0.78f)

        // Glowing warm shopfront glass window & door frame
        b.addBox(frontX, 1.55f, z, 0.16f, 2.3f, 5.2f, 0.98f, 0.86f, 0.62f, 0.58f)
        b.addBox(frontX + outSign * 0.04f, 1.55f, z - 0.8f, 0.16f, 2.3f, 0.14f, 0.18f, 0.20f, 0.24f)
        b.addBox(frontX + outSign * 0.04f, 1.55f, z + 0.8f, 0.16f, 2.3f, 0.14f, 0.18f, 0.20f, 0.24f)

        // Striped awning overhanging sidewalk
        val awningX = frontX + outSign * 0.85f
        for (s in -2..2) {
            val isWhite = (s % 2 == 0)
            val ar = if (isWhite) 0.95f else awningR
            val ag = if (isWhite) 0.95f else awningG
            val ab = if (isWhite) 0.95f else awningB
            b.addBox(awningX, 2.86f, z + s * 1.1f, 1.75f, 0.18f, 1.08f, ar, ag, ab)
        }

        // Protruding sign frame bracket holding the forward-facing Persian signboard
        val signX = if (isLeft) -10.8f else 10.8f
        b.addBox(frontX + outSign * 1.4f, 3.85f, z + 2.4f, 2.8f, 0.14f, 0.14f, 0.24f, 0.26f, 0.30f)
        b.addBox(signX, 3.85f, z + 2.4f, 3.65f, 1.22f, 0.16f, 0.16f, 0.18f, 0.22f)

        // Extra Iranian sidewalk props!
        if (hasFruits) {
            // Colorful wooden fruit crates clearly visible along the sidewalk facing the road
            val cxCrate = frontX + outSign * 1.15f
            b.addBox(cxCrate, 0.48f, z - 1.75f, 1.05f, 0.56f, 1.35f, 0.54f, 0.34f, 0.16f)
            b.addBox(cxCrate, 0.80f, z - 1.75f, 0.96f, 0.26f, 1.24f, 0.96f, 0.14f, 0.14f) // Red apples
            b.addBox(cxCrate, 0.48f, z - 0.15f, 1.05f, 0.56f, 1.35f, 0.54f, 0.34f, 0.16f)
            b.addBox(cxCrate, 0.80f, z - 0.15f, 0.96f, 0.26f, 1.24f, 0.98f, 0.54f, 0.06f) // Oranges
            b.addBox(cxCrate, 0.48f, z + 1.45f, 1.05f, 0.56f, 1.35f, 0.54f, 0.34f, 0.16f)
            b.addBox(cxCrate, 0.80f, z + 1.45f, 0.96f, 0.26f, 1.24f, 0.14f, 0.66f, 0.20f) // Watermelons
        }
        if (hasTires) {
            // Stacked black rubber tires outside مکانیکی و پنچرگیری
            val tx = frontX + outSign * 0.90f
            b.addCylinderY(tx, 0.21f, z - 1.6f, 0.38f, 0.38f, 0.26f, 14, 0.10f, 0.10f, 0.12f)
            b.addCylinderY(tx, 0.47f, z - 1.6f, 0.38f, 0.38f, 0.26f, 14, 0.10f, 0.10f, 0.12f)
            b.addCylinderY(tx, 0.73f, z - 1.6f, 0.38f, 0.38f, 0.26f, 14, 0.10f, 0.10f, 0.12f)
            b.addCylinderY(tx, 0.21f, z + 1.6f, 0.38f, 0.38f, 0.26f, 14, 0.10f, 0.10f, 0.12f)
            b.addCylinderY(tx, 0.47f, z + 1.6f, 0.38f, 0.38f, 0.26f, 14, 0.10f, 0.10f, 0.12f)
        }
    }

    /** Iconic Iranian blue-and-steel city bus stop shelter (ایستگاه اتوبوس) */
    private fun addBusStop(b: MeshBuilder, isLeft: Boolean, z: Float) {
        val sx = if (isLeft) -11.6f else 11.6f
        val poleX = if (isLeft) -9.2f else 9.2f
        val outSign = if (isLeft) 1f else -1f

        // Shelter roof & blue trim
        b.addBox(sx, 2.75f, z, 2.2f, 0.16f, 4.6f, 0.08f, 0.48f, 0.80f)
        b.addBox(sx, 2.66f, z, 2.0f, 0.08f, 4.4f, 0.88f, 0.90f, 0.94f)
        // Rear glass panel + frame posts
        b.addBox(sx - outSign * 0.95f, 1.45f, z, 0.08f, 2.35f, 4.3f, 0.66f, 0.82f, 0.92f, 0.12f)
        b.addBox(sx - outSign * 0.95f, 1.45f, z - 2.1f, 0.14f, 2.55f, 0.14f, 0.32f, 0.36f, 0.42f)
        b.addBox(sx - outSign * 0.95f, 1.45f, z + 2.1f, 0.14f, 2.55f, 0.14f, 0.32f, 0.36f, 0.42f)
        b.addBox(sx + outSign * 0.85f, 1.45f, z - 2.1f, 0.12f, 2.55f, 0.12f, 0.32f, 0.36f, 0.42f)
        b.addBox(sx + outSign * 0.85f, 1.45f, z + 2.1f, 0.12f, 2.55f, 0.12f, 0.32f, 0.36f, 0.42f)
        // Wooden passenger bench
        b.addBox(sx - outSign * 0.4f, 0.64f, z, 0.56f, 0.10f, 3.0f, 0.58f, 0.38f, 0.20f)
        b.addBox(sx - outSign * 0.4f, 0.42f, z - 1.2f, 0.10f, 0.42f, 0.10f, 0.24f, 0.26f, 0.30f)
        b.addBox(sx - outSign * 0.4f, 0.42f, z + 1.2f, 0.10f, 0.42f, 0.10f, 0.24f, 0.26f, 0.30f)
        // Tall bus stop sign pole backing (Persian sign texture drawn at poleX, y=2.75, z+2.5..2.68)
        b.addCylinderY(poleX, 0.20f, z + 2.5f, 0.07f, 0.06f, 2.55f, 8, 0.72f, 0.76f, 0.82f)
        b.addBox(poleX, 2.75f, z + 2.5f, 1.58f, 1.12f, 0.12f, 0.04f, 0.42f, 0.72f)
    }

    private fun addLampPost(b: MeshBuilder, x: Float, z: Float, inwardSign: Float) {
        b.addCylinderY(x, 0f, z, 0.14f, 0.09f, 6.8f, 8, 0.48f, 0.52f, 0.58f)
        b.addBox(x + inwardSign * 1.1f, 6.75f, z, 2.2f, 0.12f, 0.12f, 0.52f, 0.56f, 0.62f)
        b.addBox(x + inwardSign * 2.1f, 6.62f, z, 0.55f, 0.16f, 0.34f, 1.0f, 0.78f, 0.36f, 1.0f)
    }

    private fun addApartmentBuilding(
        b: MeshBuilder,
        x: Float, z: Float,
        w: Float, h: Float, d: Float,
        r: Float, g: Float, bl: Float,
        warmWindows: Boolean,
        roofStyle: Int = 0,
    ) {
        b.addBox(x, h * 0.5f, z, w, h, d, r, g, bl)
        // Contrasting cornice parapet rim
        b.addBox(x, h + 0.35f, z, w + 0.5f, 0.7f, d + 0.5f, r * 0.78f, g * 0.78f, bl * 0.80f)

        // Distinct architectural rooflines (penthouse, mechanical deck, antenna spire)
        when (roofStyle) {
            1 -> {
                b.addBox(x, h + 1.8f, z - d * 0.12f, w * 0.56f, 2.4f, d * 0.54f, r * 0.86f, g * 0.86f, bl * 0.88f)
                b.addBox(x + w * 0.25f, h + 1.3f, z + d * 0.25f, 1.6f, 1.4f, 1.6f, 0.72f, 0.76f, 0.80f)
            }
            2 -> {
                b.addBox(x, h + 2.5f, z, w * 0.72f, 3.8f, d * 0.72f, r * 0.82f, g * 0.86f, bl * 0.90f)
                b.addBox(x, h + 4.6f, z, w * 0.76f, 0.4f, d * 0.76f, 0.98f, 0.84f, 0.46f, 0.75f)
                b.addCylinderY(x, h + 4.4f, z, 0.22f, 0.08f, 7.5f, 8, 0.78f, 0.82f, 0.88f)
                b.addCylinderY(x, h + 11.9f, z, 0.28f, 0.10f, 0.6f, 8, 1.0f, 0.22f, 0.20f, 1.0f)
            }
        }

        if (warmWindows) {
            val rows = (h / 4.8f).toInt().coerceIn(2, 8)
            val faceX = if (x < 0) x + w * 0.5f + 0.08f else x - w * 0.5f - 0.08f
            val frontZ = z + d * 0.5f + 0.08f
            for (row in 1..rows) {
                val wy = row * 4.2f
                if (wy > h - 1.4f) continue
                val litA = (row + (x.toInt())) % 3 != 0
                val wr = if (litA) 1.0f else 0.26f
                val wg = if (litA) 0.82f else 0.34f
                val wb = if (litA) 0.44f else 0.46f
                val em = if (litA) 0.78f else 0.12f
                // Road-facing side windows
                b.addBox(faceX, wy, z - d * 0.24f, 0.12f, 1.4f, 1.7f, wr, wg, wb, em)
                b.addBox(faceX, wy, z + d * 0.24f, 0.12f, 1.4f, 1.7f, 1.0f, 0.76f, 0.40f, 0.58f)
                // Forward-facing (+Z) windows visible from oncoming car!
                b.addBox(x - w * 0.24f, wy, frontZ, 1.7f, 1.35f, 0.12f, 1.0f, 0.80f, 0.42f, 0.65f)
                b.addBox(x + w * 0.24f, wy, frontZ, 1.7f, 1.35f, 0.12f, wr, wg, wb, em)
            }
        }
    }

    private fun addCypressTree(b: MeshBuilder, x: Float, z: Float, scale: Float) {
        b.addCylinderY(x, 0.2f, z, 0.22f * scale, 0.14f * scale, 2.0f * scale, 8, 0.34f, 0.22f, 0.14f)
        b.addCylinderY(x, 1.8f * scale, z, 1.55f * scale, 0.15f * scale, 5.4f * scale, 9, 0.14f, 0.38f, 0.18f)
    }

    private fun addPalmTree(b: MeshBuilder, x: Float, z: Float) {
        b.addCylinderY(x, 0.2f, z, 0.32f, 0.20f, 7.0f, 8, 0.48f, 0.33f, 0.18f)
        for (i in 0 until 6) {
            val ang = i * (Math.PI.toFloat() * 2f / 6f)
            val lx = x + cos(ang) * 1.4f
            val lz = z + sin(ang) * 1.4f
            b.addBox(lx, 7.1f, lz, 2.6f, 0.22f, 0.7f, 0.24f, 0.48f, 0.18f)
        }
    }

    private fun addBadgir(b: MeshBuilder, x: Float, z: Float, heightScale: Float = 1f) {
        val mr = 0.78f; val mg = 0.56f; val mb = 0.35f
        val towerH = 7.6f * heightScale
        b.addBox(x, 2.8f, z, 10f, 5.6f, 9f, mr, mg, mb)
        b.addBox(x, 5.6f + towerH * 0.5f - 0.6f, z, 3.6f, towerH, 3.2f, mr * 1.05f, mg * 1.05f, mb * 1.02f)
        val slotY = 5.6f + towerH * 0.65f
        b.addBox(x - 0.8f, slotY, z + 1.65f, 0.35f, 3.0f, 0.1f, 0.20f, 0.12f, 0.08f)
        b.addBox(x, slotY, z + 1.65f, 0.35f, 3.0f, 0.1f, 0.20f, 0.12f, 0.08f)
        b.addBox(x + 0.8f, slotY, z + 1.65f, 0.35f, 3.0f, 0.1f, 0.20f, 0.12f, 0.08f)
        b.addBox(x, 5.2f + towerH, z, 4.1f, 0.5f, 3.7f, mr * 0.9f, mg * 0.9f, mb * 0.9f)
    }

    private fun addDesertDome(b: MeshBuilder, x: Float, z: Float, scale: Float) {
        val mr = 0.82f; val mg = 0.64f; val mb = 0.44f
        b.addBox(x, 2.4f * scale, z, 9f * scale, 4.8f * scale, 8.5f * scale, mr, mg, mb)
        b.addCylinderY(x, 4.8f * scale, z, 3.2f * scale, 1.9f * scale, 2.4f * scale, 14, mr * 1.04f, mg * 1.02f, mb * 0.98f)
        b.addCylinderY(x, 7.2f * scale, z, 1.9f * scale, 0.18f * scale, 1.6f * scale, 14, 0.12f, 0.64f, 0.60f)
    }

    /** Sleek sculpted bird body aligned flying toward +X (dark slate silhouette visible against bright & sunset skies) */
    fun buildBirdBody(): GpuMesh {
        val b = MeshBuilder()
        // Torso & head
        b.addEllipsoid(0f, 0f, 0f, 0.68f, 0.24f, 0.24f, 6, 8, 0.14f, 0.16f, 0.22f, 0.05f)
        b.addEllipsoid(0.62f, 0.12f, 0f, 0.26f, 0.20f, 0.19f, 5, 8, 0.12f, 0.14f, 0.20f, 0.05f)
        // Beak & fanned tail
        b.addBox(0.95f, 0.11f, 0f, 0.28f, 0.08f, 0.08f, 0.85f, 0.62f, 0.20f, 0.08f)
        b.addQuad(-0.55f, 0.02f, 0f, -1.25f, 0.08f, -0.40f, -1.25f, 0.08f, 0.40f, -0.55f, 0.02f, 0f, 0.16f, 0.18f, 0.24f, 0.05f)
        b.addQuad(-0.55f, 0.02f, 0f, -1.25f, 0.08f, 0.40f, -1.25f, 0.08f, -0.40f, -0.55f, 0.02f, 0f, 0.14f, 0.16f, 0.22f, 0.05f)
        return b.build()
    }

    /** Articulated gull-like wing hinged along the X-axis (z=0 pivot) so X-rotation flaps smoothly up & down */
    fun buildBirdWing(isRight: Boolean): GpuMesh {
        val b = MeshBuilder()
        val s = if (isRight) 1f else -1f
        val r = 0.13f; val g = 0.15f; val bl = 0.21f
        // Inner swept airfoil panel (visible from above & below via double-sided quads)
        val z1 = s * 0.95f
        val z2 = s * 1.92f
        if (isRight) {
            b.addQuad(-0.34f, 0f, 0f, 0.36f, 0f, 0f, 0.10f, 0.18f, z1, -0.42f, 0.16f, z1, r, g, bl, 0.05f)
            b.addQuad(-0.34f, 0f, 0f, -0.42f, 0.16f, z1, 0.10f, 0.18f, z1, 0.36f, 0f, 0f, r * 0.85f, g * 0.85f, bl * 0.85f, 0.05f)
            // Outer tapered wingtip
            b.addTri(-0.42f, 0.16f, z1, 0.10f, 0.18f, z1, -0.48f, -0.06f, z2, r, g, bl, 0.05f)
            b.addTri(-0.42f, 0.16f, z1, -0.48f, -0.06f, z2, 0.10f, 0.18f, z1, r * 0.85f, g * 0.85f, bl * 0.85f, 0.05f)
        } else {
            b.addQuad(0.36f, 0f, 0f, -0.34f, 0f, 0f, -0.42f, 0.16f, z1, 0.10f, 0.18f, z1, r, g, bl, 0.05f)
            b.addQuad(0.36f, 0f, 0f, 0.10f, 0.18f, z1, -0.42f, 0.16f, z1, -0.34f, 0f, 0f, r * 0.85f, g * 0.85f, bl * 0.85f, 0.05f)
            b.addTri(0.10f, 0.18f, z1, -0.42f, 0.16f, z1, -0.48f, -0.06f, z2, r, g, bl, 0.05f)
            b.addTri(0.10f, 0.18f, z1, -0.48f, -0.06f, z2, -0.42f, 0.16f, z1, r * 0.85f, g * 0.85f, bl * 0.85f, 0.05f)
        }
        return b.build()
    }

    /** Sleek commercial jet airliner flying toward +X with Iranian turquoise tail livery, engines, nav lights & contrails */
    fun buildAirplaneBody(): GpuMesh {
        val b = MeshBuilder()
        // Glossy white pressurized fuselage
        b.addEllipsoid(0f, 0f, 0f, 7.6f, 1.15f, 1.18f, 10, 14, 0.96f, 0.97f, 0.99f, 0.32f)
        // Lower belly blue-grey stripe
        b.addBox(-0.2f, -0.62f, 0f, 9.6f, 0.32f, 1.65f, 0.72f, 0.78f, 0.86f, 0.18f)
        // Dark cockpit windshield
        b.addBox(5.65f, 0.42f, 0f, 1.35f, 0.38f, 1.18f, 0.12f, 0.18f, 0.28f, 0.10f)
        // Subtle turquoise airline stripe along fuselage sides
        b.addBox(-0.6f, 0.08f, 1.05f, 9.8f, 0.26f, 0.14f, 0.06f, 0.62f, 0.68f, 0.25f)
        b.addBox(-0.6f, 0.08f, -1.05f, 9.8f, 0.26f, 0.14f, 0.06f, 0.62f, 0.68f, 0.25f)

        // Swept main wings (right +Z and left -Z)
        for (s in listOf(-1f, 1f)) {
            val w1 = s * 0.9f
            val w2 = s * 7.8f
            b.addQuad(1.8f, -0.18f, w1, -1.5f, -0.18f, w1, -3.2f, 0.22f, w2, -1.7f, 0.22f, w2, 0.92f, 0.94f, 0.97f, 0.28f)
            b.addQuad(1.8f, -0.18f, w1, -1.7f, 0.22f, w2, -3.2f, 0.22f, w2, -1.5f, -0.18f, w1, 0.80f, 0.84f, 0.90f, 0.22f)
            // Under-wing jet engine pod
            b.addEllipsoid(0.35f, -0.82f, s * 3.15f, 1.35f, 0.48f, 0.48f, 6, 10, 0.78f, 0.82f, 0.88f, 0.20f)
            // Winglet tip
            b.addBox(-2.55f, 0.68f, w2, 1.15f, 0.98f, 0.12f, 0.06f, 0.62f, 0.68f, 0.28f)
            // Glowing crisp white jet contrail ribbon trailing far behind each engine
            b.addBox(-19.5f, -0.82f, s * 3.15f, 36.0f, 0.28f, 0.36f, 0.98f, 0.98f, 1.0f, 0.78f)
            b.addBox(-11.0f, -0.82f, s * 3.15f, 18.0f, 0.42f, 0.52f, 1.0f, 1.0f, 1.0f, 0.88f)
        }
        // Wingtip navigation lights (Red = port / -Z, Green = starboard / +Z)
        b.addEllipsoid(-2.45f, 0.28f, -7.85f, 0.28f, 0.28f, 0.28f, 5, 6, 1.0f, 0.16f, 0.16f, 1.0f)
        b.addEllipsoid(-2.45f, 0.28f, 7.85f, 0.28f, 0.28f, 0.28f, 5, 6, 0.18f, 1.0f, 0.36f, 1.0f)

        // Vertical tail stabilizer fin (Persian turquoise livery!)
        b.addBox(-5.8f, 2.25f, 0f, 2.8f, 3.2f, 0.22f, 0.06f, 0.62f, 0.68f, 0.30f)
        b.addBox(-6.3f, 2.65f, 0f, 2.2f, 1.2f, 0.26f, 0.96f, 0.76f, 0.24f, 0.42f)
        // Horizontal tailplanes
        b.addBox(-6.35f, 0.25f, 0f, 1.85f, 0.18f, 5.2f, 0.92f, 0.94f, 0.98f, 0.26f)
        return b.build()
    }

    /** Blinking aviation strobe beacon under/atop airliner fuselage */
    fun buildAirplaneStrobe(): GpuMesh {
        val b = MeshBuilder()
        b.addEllipsoid(0f, 1.28f, 0f, 0.42f, 0.42f, 0.42f, 5, 8, 1.0f, 0.92f, 0.80f, 1.0f)
        b.addEllipsoid(-0.6f, -1.25f, 0f, 0.38f, 0.38f, 0.38f, 5, 8, 1.0f, 0.20f, 0.20f, 1.0f)
        return b.build()
    }
}
