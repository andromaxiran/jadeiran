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
        val z1 = SEGMENT_LEN * 0.5f

        // Outer terrain ground planes
        b.addQuad(-130f, -0.06f, z1, -HALF_ROAD, -0.06f, z1, -HALF_ROAD, -0.06f, z0, -130f, -0.06f, z0, gr, gg, gb)
        b.addQuad(HALF_ROAD, -0.06f, z1, 130f, -0.06f, z1, 130f, -0.06f, z0, HALF_ROAD, -0.06f, z0, gr, gg, gb)

        // Asphalt surface
        b.addQuad(-HALF_ROAD, 0f, z1, HALF_ROAD, 0f, z1, HALF_ROAD, 0f, z0, -HALF_ROAD, 0f, z0, rr, rg, rb)

        // Raised tiled sidewalks along both edges in Tehran & desert town oasis
        if (env != IranEnvironment.CHALUS_ROAD) {
            val sideR = if (env == IranEnvironment.TEHRAN_HEMMAT) 0.44f else 0.72f
            val sideG = if (env == IranEnvironment.TEHRAN_HEMMAT) 0.46f else 0.60f
            val sideB = if (env == IranEnvironment.TEHRAN_HEMMAT) 0.50f else 0.44f
            b.addBox(-10.8f, 0.10f, 0f, 6.2f, 0.22f, SEGMENT_LEN, sideR, sideG, sideB)
            b.addBox(10.8f, 0.10f, 0f, 6.2f, 0.22f, SEGMENT_LEN, sideR, sideG, sideB)
            // Subtle sidewalk paving seam lines every 5m
            for (p in -3..3) {
                val pz = p * 5f
                b.addQuad(-13.8f, 0.215f, pz + 0.08f, -7.8f, 0.215f, pz + 0.08f, -7.8f, 0.215f, pz - 0.08f, -13.8f, 0.215f, pz - 0.08f, sideR * 0.78f, sideG * 0.78f, sideB * 0.78f)
                b.addQuad(7.8f, 0.215f, pz + 0.08f, 13.8f, 0.215f, pz + 0.08f, 13.8f, 0.215f, pz - 0.08f, 7.8f, 0.215f, pz - 0.08f, sideR * 0.78f, sideG * 0.78f, sideB * 0.78f)
            }
            // Yellow tactile pedestrian edge strip near curb
            b.addQuad(-8.35f, 0.216f, z1, -8.10f, 0.216f, z1, -8.10f, 0.216f, z0, -8.35f, 0.216f, z0, 0.90f, 0.72f, 0.16f)
            b.addQuad(8.10f, 0.216f, z1, 8.35f, 0.216f, z1, 8.35f, 0.216f, z0, 8.10f, 0.216f, z0, 0.90f, 0.72f, 0.16f)
        }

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

        // Guardrail only on Chalus mountain road so city sidewalks stay open for bus stops & shops!
        if (env == IranEnvironment.CHALUS_ROAD) {
            for (i in 0 until 4) {
                val pz = z0 + i * 10f + 5f
                b.addBox(-HALF_ROAD - 0.95f, 0.52f, pz, 0.14f, 0.72f, 0.14f, 0.6f, 0.64f, 0.7f)
                b.addBox(HALF_ROAD + 0.95f, 0.52f, pz, 0.14f, 0.72f, 0.14f, 0.6f, 0.64f, 0.7f)
            }
            b.addBox(-HALF_ROAD - 0.95f, 0.74f, 0f, 0.10f, 0.24f, SEGMENT_LEN, 0.76f, 0.79f, 0.84f)
            b.addBox(HALF_ROAD + 0.95f, 0.74f, 0f, 0.10f, 0.24f, SEGMENT_LEN, 0.76f, 0.79f, 0.84f)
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

    /** Side-road Iranian highway props: shops, fruit stand, bakery, mechanic, bus stop, lamps, trees */
    fun buildSidePropBlock(env: IranEnvironment): GpuMesh {
        val b = MeshBuilder()
        when (env) {
            IranEnvironment.TEHRAN_HEMMAT -> {
                addLampPost(b, -8.35f, -12f, 1f)
                addLampPost(b, 8.35f, 6f, -1f)

                // Left side shops facing road: میوه فروشی + ایستگاه اتوبوس + نانوایی سنگک + مکانیکی
                addShopUnit(b, isLeft = true, z = -11f, awningR = 0.12f, awningG = 0.58f, awningB = 0.28f, wallR = 0.78f, wallG = 0.76f, wallB = 0.72f, hasFruits = true, hasTires = false)
                addBusStop(b, isLeft = true, z = 1.5f)
                addShopUnit(b, isLeft = true, z = 12.5f, awningR = 0.76f, awningG = 0.36f, awningB = 0.10f, wallR = 0.72f, wallG = 0.56f, wallB = 0.42f, hasFruits = false, hasTires = false)

                // Right side shops facing road: سوپرمارکت + کبابی و رستوران + داروخانه / کافی‌شاپ
                addShopUnit(b, isLeft = false, z = -12f, awningR = 0.10f, awningG = 0.36f, awningB = 0.76f, wallR = 0.76f, wallG = 0.78f, wallB = 0.82f, hasFruits = false, hasTires = false)
                addShopUnit(b, isLeft = false, z = 0f, awningR = 0.74f, awningG = 0.14f, awningB = 0.14f, wallR = 0.82f, wallG = 0.74f, wallB = 0.66f, hasFruits = false, hasTires = false)
                addShopUnit(b, isLeft = false, z = 12.5f, awningR = 0.18f, awningG = 0.22f, awningB = 0.28f, wallR = 0.58f, wallG = 0.60f, wallB = 0.64f, hasFruits = false, hasTires = true)

                // Apartment towers rising behind the shops
                addApartmentBuilding(b, -26f, -6f, 10f, 28f, 10f, 0.30f, 0.33f, 0.42f, true)
                addApartmentBuilding(b, -34f, 11f, 12f, 36f, 12f, 0.24f, 0.28f, 0.38f, true)
                addApartmentBuilding(b, 27f, 4f, 11f, 32f, 11f, 0.28f, 0.31f, 0.40f, true)
                addApartmentBuilding(b, 38f, -12f, 13f, 24f, 11f, 0.34f, 0.34f, 0.42f, true)

                // Speed limit pole on right curb
                b.addCylinderY(8.6f, 0.20f, -5.5f, 0.06f, 0.055f, 2.3f, 8, 0.72f, 0.75f, 0.80f)
                // Street cypress trees on sidewalk pockets
                addCypressTree(b, -12.6f, -2.5f, 0.88f)
                addCypressTree(b, 12.6f, 6.2f, 0.85f)
                // Tall roadside sign pole backing for creator billboard
                b.addCylinderY(-11.4f, 0.20f, 17.5f, 0.16f, 0.14f, 4.6f, 8, 0.46f, 0.50f, 0.56f)
            }

            IranEnvironment.CHALUS_ROAD -> {
                addLampPost(b, -8.5f, -4f, 1f)
                addCypressTree(b, -11.5f, -10f, 1.25f)
                addCypressTree(b, -14.5f, 6f, 1.45f)
                addCypressTree(b, -20.0f, 0f, 1.7f)
                addCypressTree(b, 11.8f, -4f, 1.3f)
                addCypressTree(b, 15.2f, 10f, 1.55f)
                addCypressTree(b, 21.0f, -9f, 1.6f)
                // Roadside Chalus kababi/rest stop + fruit stand
                addShopUnit(b, isLeft = true, z = -2f, awningR = 0.76f, awningG = 0.14f, awningB = 0.14f, wallR = 0.74f, wallG = 0.68f, wallB = 0.60f, hasFruits = false, hasTires = false)
                addShopUnit(b, isLeft = false, z = 4f, awningR = 0.12f, awningG = 0.58f, awningB = 0.28f, wallR = 0.76f, wallG = 0.74f, wallB = 0.68f, hasFruits = true, hasTires = false)
                // Rocky cliffs flanking the mountain road
                b.addCylinderY(-30f, -2f, 0f, 16f, 7f, 18f, 7, 0.42f, 0.40f, 0.36f)
                b.addCylinderY(32f, -2f, -6f, 18f, 6f, 22f, 7, 0.38f, 0.39f, 0.35f)
            }

            IranEnvironment.MARANJAB_DESERT -> {
                addLampPost(b, -8.4f, 0f, 1f)
                // Desert town oasis shops & bus stop
                addShopUnit(b, isLeft = true, z = -8f, awningR = 0.12f, awningG = 0.58f, awningB = 0.28f, wallR = 0.78f, wallG = 0.62f, wallB = 0.44f, hasFruits = true, hasTires = false)
                addBusStop(b, isLeft = false, z = 6f)
                addShopUnit(b, isLeft = false, z = -10f, awningR = 0.36f, awningG = 0.18f, awningB = 0.06f, wallR = 0.76f, wallG = 0.60f, wallB = 0.42f, hasFruits = false, hasTires = false)
                // Traditional Persian mud-brick windcatchers (بادگیر)
                addBadgir(b, -23f, -4f)
                addBadgir(b, 26f, 9f)
                // Oasis palm trees
                addPalmTree(b, -12.6f, 9f)
                addPalmTree(b, 12.8f, -3f)
                addPalmTree(b, 18f, 13f)
                // Creator billboard pole
                b.addCylinderY(-11.4f, 0.20f, 16f, 0.16f, 0.14f, 4.6f, 8, 0.46f, 0.50f, 0.56f)
            }
        }
        return b.build()
    }

    /** Crisp Persian textured signboards mapped to each repeating road segment */
    fun signPlacements(env: IranEnvironment, segmentIdx: Int): List<SignPlacement> {
        val list = ArrayList<SignPlacement>()
        when (env) {
            IranEnvironment.TEHRAN_HEMMAT -> {
                // Alternating rich variety of authentic Iranian shop signs facing oncoming driver (+Z)
                val even = segmentIdx % 2 == 0
                list.add(SignPlacement(PersianSignRenderer.SignId.SHOP_FRUIT, -10.8f, 3.85f, -8.5f, 3.5f, 1.1f))
                list.add(SignPlacement(PersianSignRenderer.SignId.BUS_STOP, -9.2f, 2.75f, 4.1f, 1.5f, 1.05f))
                list.add(
                    SignPlacement(
                        if (even) PersianSignRenderer.SignId.SHOP_BAKERY else PersianSignRenderer.SignId.SHOP_PHARMACY,
                        -10.8f, 3.85f, 15.0f, 3.5f, 1.1f,
                    )
                )
                list.add(
                    SignPlacement(
                        if (even) PersianSignRenderer.SignId.SHOP_SUPERMARKET else PersianSignRenderer.SignId.SHOP_COFFEE,
                        10.8f, 3.85f, -9.5f, 3.5f, 1.1f,
                    )
                )
                list.add(SignPlacement(PersianSignRenderer.SignId.SHOP_KABABI, 10.8f, 3.85f, 2.5f, 3.5f, 1.1f))
                list.add(SignPlacement(PersianSignRenderer.SignId.SHOP_MECHANIC, 10.8f, 3.85f, 15.0f, 3.6f, 1.12f))
                list.add(SignPlacement(PersianSignRenderer.SignId.STREET_SPEED, 8.6f, 2.75f, -5.4f, 1.25f, 1.25f))
                if (segmentIdx % 2 == 0) {
                    list.add(SignPlacement(PersianSignRenderer.SignId.STREET_CREATOR, -11.4f, 5.15f, 17.70f, 4.6f, 1.45f))
                } else {
                    list.add(SignPlacement(PersianSignRenderer.SignId.STREET_HEMMAT, -11.4f, 5.05f, 17.70f, 3.4f, 1.40f))
                }
            }

            IranEnvironment.CHALUS_ROAD -> {
                list.add(SignPlacement(PersianSignRenderer.SignId.SHOP_KABABI, -10.8f, 3.85f, 0.55f, 3.5f, 1.1f))
                list.add(SignPlacement(PersianSignRenderer.SignId.SHOP_FRUIT, 10.8f, 3.85f, 6.55f, 3.5f, 1.1f))
            }

            IranEnvironment.MARANJAB_DESERT -> {
                list.add(SignPlacement(PersianSignRenderer.SignId.SHOP_FRUIT, -10.8f, 3.85f, -5.45f, 3.5f, 1.1f))
                list.add(SignPlacement(PersianSignRenderer.SignId.BUS_STOP, 9.2f, 2.75f, 8.60f, 1.5f, 1.05f))
                list.add(SignPlacement(PersianSignRenderer.SignId.SHOP_COFFEE, 10.8f, 3.85f, -7.45f, 3.5f, 1.1f))
                list.add(SignPlacement(PersianSignRenderer.SignId.STREET_CREATOR, -11.4f, 5.15f, 16.20f, 4.6f, 1.45f))
            }
        }
        return list
    }

    /** Walking pedestrians placed along the left and right sidewalks of each segment */
    fun pedestrianPlacements(env: IranEnvironment): List<PedestrianPlacement> {
        return when (env) {
            IranEnvironment.TEHRAN_HEMMAT -> listOf(
                PedestrianPlacement(-9.4f, -14f, 0, 1f, 1.15f, 0.0f),
                PedestrianPlacement(-10.1f, 0.5f, 1, -1f, 0.95f, 1.6f),
                PedestrianPlacement(-9.3f, 9f, 3, 1f, 1.25f, 3.1f),
                PedestrianPlacement(9.4f, -6f, 2, -1f, 1.10f, 0.8f),
                PedestrianPlacement(10.0f, 5.5f, 4, 1f, 1.05f, 2.4f),
                PedestrianPlacement(9.5f, 16f, 0, -1f, 1.20f, 4.2f),
            )
            IranEnvironment.MARANJAB_DESERT -> listOf(
                PedestrianPlacement(-9.5f, -4f, 1, 1f, 0.95f, 0.5f),
                PedestrianPlacement(9.5f, 7f, 3, -1f, 1.0f, 2.1f),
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

    /** Exhaust nitro flame cone */
    fun buildNitroFlame(): GpuMesh {
        val b = MeshBuilder()
        b.addCylinderY(0f, 0f, 0f, 0.16f, 0.02f, 1.3f, 10, 0.18f, 0.78f, 1.0f, 1.0f)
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
            // Wooden fruit crates stacked outside the میوه فروشی
            val cxCrate = frontX + outSign * 0.72f
            b.addBox(cxCrate, 0.45f, z - 1.7f, 0.9f, 0.5f, 1.3f, 0.52f, 0.34f, 0.18f)
            b.addBox(cxCrate, 0.74f, z - 1.7f, 0.82f, 0.22f, 1.2f, 0.92f, 0.16f, 0.14f) // Red apples
            b.addBox(cxCrate, 0.45f, z - 0.1f, 0.9f, 0.5f, 1.3f, 0.52f, 0.34f, 0.18f)
            b.addBox(cxCrate, 0.74f, z - 0.1f, 0.82f, 0.22f, 1.2f, 0.96f, 0.54f, 0.08f) // Oranges
            b.addBox(cxCrate, 0.45f, z + 1.5f, 0.9f, 0.5f, 1.3f, 0.52f, 0.34f, 0.18f)
            b.addBox(cxCrate, 0.74f, z + 1.5f, 0.82f, 0.22f, 1.2f, 0.18f, 0.62f, 0.20f) // Watermelons
        }
        if (hasTires) {
            // Stacked black rubber tires outside مکانیکی و پنچرگیری
            val tx = frontX + outSign * 0.85f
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
        // Tall bus stop sign pole backing (Persian sign texture drawn at poleX, y=2.75, z+2.5..2.6)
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

    private fun addBadgir(b: MeshBuilder, x: Float, z: Float) {
        val mr = 0.76f; val mg = 0.54f; val mb = 0.34f
        b.addBox(x, 2.8f, z, 10f, 5.6f, 9f, mr, mg, mb)
        b.addBox(x, 8.8f, z, 3.6f, 7.6f, 3.2f, mr * 1.05f, mg * 1.05f, mb * 1.02f)
        b.addBox(x - 0.8f, 10.6f, z + 1.65f, 0.35f, 3.2f, 0.1f, 0.20f, 0.12f, 0.08f)
        b.addBox(x, 10.6f, z + 1.65f, 0.35f, 3.2f, 0.1f, 0.20f, 0.12f, 0.08f)
        b.addBox(x + 0.8f, 10.6f, z + 1.65f, 0.35f, 3.2f, 0.1f, 0.20f, 0.12f, 0.08f)
        b.addBox(x, 12.8f, z, 4.1f, 0.5f, 3.7f, mr * 0.9f, mg * 0.9f, mb * 0.9f)
    }
}
