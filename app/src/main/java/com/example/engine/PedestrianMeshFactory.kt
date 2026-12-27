package com.example.engine

/**
 * High-detail articulated 3D pedestrian meshes for lively Iranian sidewalks & crosswalks.
 * Sculpted with smooth ellipsoidal heads, facial features, layered hair/hijabs, rounded
 * shoulders, tailored coats/manteaus, belts, backpacks/bags, tapered limbs, and sneakers.
 */
object PedestrianMeshFactory {

    enum class Accessory {
        NONE,
        BACKPACK,
        TOTE_BAG,
        JACKET_COLLAR,
    }

    data class OutfitPalette(
        val topR: Float, val topG: Float, val topB: Float,
        val innerR: Float, val innerG: Float, val innerB: Float,
        val pantsR: Float, val pantsG: Float, val pantsB: Float,
        val shoeR: Float, val shoeG: Float, val shoeB: Float,
        val headCoverR: Float, val headCoverG: Float, val headCoverB: Float,
        val skinR: Float, val skinG: Float, val skinB: Float,
        val isHijab: Boolean,
        val accessory: Accessory = Accessory.NONE,
        val heightScale: Float = 1.0f,
    )

    data class PedestrianParts(
        val bodyMesh: GpuMesh,
        val legMesh: GpuMesh,
        val armMesh: GpuMesh,
        val heightScale: Float,
    )

    val outfits = listOf(
        // Navy manteau, crisp cream inner shirt & turquoise Persian scarf
        OutfitPalette(
            topR = 0.12f, topG = 0.22f, topB = 0.40f,
            innerR = 0.92f, innerG = 0.89f, innerB = 0.82f,
            pantsR = 0.10f, pantsG = 0.12f, pantsB = 0.18f,
            shoeR = 0.88f, shoeG = 0.88f, shoeB = 0.90f,
            headCoverR = 0.04f, headCoverG = 0.68f, headCoverB = 0.62f,
            skinR = 0.88f, skinG = 0.70f, skinB = 0.56f,
            isHijab = true,
            accessory = Accessory.TOTE_BAG,
            heightScale = 0.96f,
        ),
        // Warm cream overshirt, dark tee & slim charcoal jeans with backpack
        OutfitPalette(
            topR = 0.86f, topG = 0.80f, topB = 0.70f,
            innerR = 0.18f, innerG = 0.22f, innerB = 0.28f,
            pantsR = 0.16f, pantsG = 0.20f, pantsB = 0.28f,
            shoeR = 0.90f, shoeG = 0.88f, shoeB = 0.84f,
            headCoverR = 0.14f, headCoverG = 0.10f, headCoverB = 0.08f,
            skinR = 0.82f, skinG = 0.62f, skinB = 0.48f,
            isHijab = false,
            accessory = Accessory.BACKPACK,
            heightScale = 1.03f,
        ),
        // Burgundy tailored jacket over white shirt & dark trousers
        OutfitPalette(
            topR = 0.56f, topG = 0.14f, topB = 0.20f,
            innerR = 0.92f, innerG = 0.92f, innerB = 0.94f,
            pantsR = 0.14f, pantsG = 0.15f, pantsB = 0.19f,
            shoeR = 0.14f, shoeG = 0.12f, shoeB = 0.12f,
            headCoverR = 0.12f, headCoverG = 0.09f, headCoverB = 0.08f,
            skinR = 0.85f, skinG = 0.66f, skinB = 0.52f,
            isHijab = false,
            accessory = Accessory.JACKET_COLLAR,
            heightScale = 1.05f,
        ),
        // Olive manteau & warm saffron hijab scarf
        OutfitPalette(
            topR = 0.28f, topG = 0.38f, topB = 0.24f,
            innerR = 0.90f, innerG = 0.86f, innerB = 0.78f,
            pantsR = 0.15f, pantsG = 0.16f, pantsB = 0.18f,
            shoeR = 0.42f, shoeG = 0.26f, shoeB = 0.16f,
            headCoverR = 0.92f, headCoverG = 0.68f, headCoverB = 0.14f,
            skinR = 0.86f, skinG = 0.68f, skinB = 0.54f,
            isHijab = true,
            accessory = Accessory.NONE,
            heightScale = 0.95f,
        ),
        // Steel-blue denim jacket, grey shirt & khaki chinos
        OutfitPalette(
            topR = 0.22f, topG = 0.44f, topB = 0.72f,
            innerR = 0.82f, innerG = 0.84f, innerB = 0.86f,
            pantsR = 0.60f, pantsG = 0.50f, pantsB = 0.36f,
            shoeR = 0.28f, shoeG = 0.20f, shoeB = 0.15f,
            headCoverR = 0.18f, headCoverG = 0.13f, headCoverB = 0.09f,
            skinR = 0.84f, skinG = 0.64f, skinB = 0.49f,
            isHijab = false,
            accessory = Accessory.BACKPACK,
            heightScale = 1.01f,
        ),
        // Plum-rose manteau & soft pearl-cream scarf
        OutfitPalette(
            topR = 0.52f, topG = 0.24f, topB = 0.36f,
            innerR = 0.94f, innerG = 0.92f, innerB = 0.90f,
            pantsR = 0.16f, pantsG = 0.16f, pantsB = 0.20f,
            shoeR = 0.18f, shoeG = 0.15f, shoeB = 0.16f,
            headCoverR = 0.90f, headCoverG = 0.84f, headCoverB = 0.78f,
            skinR = 0.89f, skinG = 0.72f, skinB = 0.58f,
            isHijab = true,
            accessory = Accessory.TOTE_BAG,
            heightScale = 0.94f,
        ),
        // Forest-green casual hoodie & dark navy joggers
        OutfitPalette(
            topR = 0.16f, topG = 0.46f, topB = 0.32f,
            innerR = 0.90f, innerG = 0.90f, innerB = 0.92f,
            pantsR = 0.12f, pantsG = 0.16f, pantsB = 0.24f,
            shoeR = 0.92f, shoeG = 0.92f, shoeB = 0.94f,
            headCoverR = 0.10f, headCoverG = 0.08f, headCoverB = 0.07f,
            skinR = 0.80f, skinG = 0.60f, skinB = 0.46f,
            isHijab = false,
            accessory = Accessory.JACKET_COLLAR,
            heightScale = 0.99f,
        ),
        // Classic charcoal overcoat, light blue shirt & dark trousers
        OutfitPalette(
            topR = 0.22f, topG = 0.24f, topB = 0.28f,
            innerR = 0.68f, innerG = 0.80f, innerB = 0.92f,
            pantsR = 0.14f, pantsG = 0.14f, pantsB = 0.17f,
            shoeR = 0.12f, shoeG = 0.10f, shoeB = 0.10f,
            headCoverR = 0.26f, headCoverG = 0.22f, headCoverB = 0.20f,
            skinR = 0.84f, skinG = 0.65f, skinB = 0.50f,
            isHijab = false,
            accessory = Accessory.NONE,
            heightScale = 1.04f,
        ),
    )

    fun buildPedestrian(p: OutfitPalette): PedestrianParts {
        val body = MeshBuilder()

        // --- Pelvis / Hips & Belt (hip pivot at y = 0.86m) ---
        body.addEllipsoid(0f, 0.88f, 0f, 0.185f, 0.115f, 0.125f, 8, 12, p.pantsR, p.pantsG, p.pantsB)
        if (!p.isHijab) {
            body.addCylinderY(0f, 0.93f, 0f, 0.172f, 0.168f, 0.05f, 12, 0.14f, 0.10f, 0.08f) // Leather belt
            body.addBox(0f, 0.955f, 0.162f, 0.06f, 0.042f, 0.02f, 0.82f, 0.72f, 0.36f)        // Brass buckle
        }

        // --- Sculpted Torso (tapered waist -> rounded chest -> broad shoulders) ---
        val shoulderW = if (p.isHijab) 0.205f else 0.235f
        body.addCylinderY(0f, 0.94f, 0f, 0.165f, 0.195f, 0.22f, 14, p.topR, p.topG, p.topB)
        body.addEllipsoid(0f, 1.24f, 0f, shoulderW, 0.195f, 0.145f, 10, 14, p.topR, p.topG, p.topB)

        // Inner shirt / open jacket front placket for crisp visual layering
        body.addEllipsoid(0f, 1.25f, 0.095f, 0.072f, 0.165f, 0.065f, 8, 10, p.innerR, p.innerG, p.innerB)
        body.addBox(-0.085f, 1.20f, 0.118f, 0.04f, 0.34f, 0.03f, p.topR * 0.82f, p.topG * 0.82f, p.topB * 0.82f)
        body.addBox(0.085f, 1.20f, 0.118f, 0.04f, 0.34f, 0.03f, p.topR * 0.82f, p.topG * 0.82f, p.topB * 0.82f)

        // Rounded shoulder caps for seamless arm joins
        body.addEllipsoid(-shoulderW, 1.35f, 0f, 0.078f, 0.078f, 0.078f, 8, 10, p.topR * 0.96f, p.topG * 0.96f, p.topB * 0.96f)
        body.addEllipsoid(shoulderW, 1.35f, 0f, 0.078f, 0.078f, 0.078f, 8, 10, p.topR * 0.96f, p.topG * 0.96f, p.topB * 0.96f)

        // Flowing tailored manteau lower coat for hijab outfits
        if (p.isHijab) {
            body.addCylinderY(0f, 0.58f, 0f, 0.235f, 0.185f, 0.38f, 14, p.topR * 0.94f, p.topG * 0.94f, p.topB * 0.94f)
            // Soft scarf tie belt
            body.addCylinderY(0f, 0.96f, 0f, 0.186f, 0.186f, 0.045f, 14, p.topR * 0.72f, p.topG * 0.72f, p.topB * 0.72f)
        }

        // --- Stylish Outfit Accessories ---
        when (p.accessory) {
            Accessory.BACKPACK -> {
                body.addEllipsoid(0f, 1.22f, -0.175f, 0.145f, 0.195f, 0.088f, 8, 12, 0.18f, 0.22f, 0.26f)
                body.addEllipsoid(0f, 1.15f, -0.238f, 0.105f, 0.085f, 0.04f, 6, 10, 0.26f, 0.30f, 0.36f)
                // Shoulder straps
                body.addBox(-0.105f, 1.29f, 0.04f, 0.036f, 0.26f, 0.22f, 0.14f, 0.16f, 0.18f)
                body.addBox(0.105f, 1.29f, 0.04f, 0.036f, 0.26f, 0.22f, 0.14f, 0.16f, 0.18f)
            }
            Accessory.TOTE_BAG -> {
                // Warm tan/coral crossbody tote resting nicely on right hip
                body.addBox(0.24f, 0.90f, 0.02f, 0.09f, 0.24f, 0.22f, 0.74f, 0.42f, 0.22f)
                body.addBox(0.24f, 1.03f, 0.02f, 0.06f, 0.03f, 0.18f, 0.56f, 0.30f, 0.14f)
            }
            Accessory.JACKET_COLLAR -> {
                body.addCylinderY(0f, 1.38f, 0f, 0.112f, 0.098f, 0.085f, 12, p.topR * 0.80f, p.topG * 0.80f, p.topB * 0.80f)
            }
            Accessory.NONE -> Unit
        }

        // --- Neck & Sculpted Human Head ---
        body.addCylinderY(0f, 1.41f, 0f, 0.060f, 0.056f, 0.11f, 10, p.skinR * 0.95f, p.skinG * 0.95f, p.skinB * 0.95f)
        body.addEllipsoid(0f, 1.595f, 0.01f, 0.112f, 0.136f, 0.118f, 10, 14, p.skinR, p.skinG, p.skinB)

        // Subtle sculpted ears & nose bridge for crisp close-up realism
        body.addEllipsoid(0f, 1.585f, 0.125f, 0.022f, 0.032f, 0.025f, 6, 8, p.skinR * 0.96f, p.skinG * 0.94f, p.skinB * 0.92f)
        if (!p.isHijab) {
            body.addEllipsoid(-0.112f, 1.590f, 0f, 0.020f, 0.034f, 0.024f, 6, 8, p.skinR * 0.92f, p.skinG * 0.90f, p.skinB * 0.88f)
            body.addEllipsoid(0.112f, 1.590f, 0f, 0.020f, 0.034f, 0.024f, 6, 8, p.skinR * 0.92f, p.skinG * 0.90f, p.skinB * 0.88f)
        }

        // Expressive eyes (sclera + dark iris) & eyebrows facing +Z
        body.addEllipsoid(-0.042f, 1.612f, 0.112f, 0.016f, 0.011f, 0.008f, 5, 6, 0.96f, 0.96f, 0.98f)
        body.addEllipsoid(0.042f, 1.612f, 0.112f, 0.016f, 0.011f, 0.008f, 5, 6, 0.96f, 0.96f, 0.98f)
        body.addEllipsoid(-0.042f, 1.612f, 0.118f, 0.009f, 0.009f, 0.006f, 5, 6, 0.10f, 0.08f, 0.07f)
        body.addEllipsoid(0.042f, 1.612f, 0.118f, 0.009f, 0.009f, 0.006f, 5, 6, 0.10f, 0.08f, 0.07f)
        body.addBox(-0.042f, 1.638f, 0.113f, 0.038f, 0.010f, 0.010f, 0.18f, 0.12f, 0.10f)
        body.addBox(0.042f, 1.638f, 0.113f, 0.038f, 0.010f, 0.010f, 0.18f, 0.12f, 0.10f)
        // Subtle smile/mouth shadow
        body.addBox(0f, 1.535f, 0.111f, 0.044f, 0.010f, 0.010f, 0.68f, 0.40f, 0.36f)

        // --- Layered Hair OR Draped Persian Hijab Scarf ---
        if (p.isHijab) {
            // Smooth outer scarf dome wrapping head naturally
            body.addEllipsoid(0f, 1.620f, -0.016f, 0.128f, 0.146f, 0.132f, 10, 14, p.headCoverR, p.headCoverG, p.headCoverB)
            // Soft shawl drape curving down onto shoulders & chest
            body.addEllipsoid(0f, 1.445f, -0.045f, 0.165f, 0.130f, 0.128f, 8, 12, p.headCoverR * 0.96f, p.headCoverG * 0.96f, p.headCoverB * 0.96f)
            body.addEllipsoid(0.045f, 1.405f, 0.082f, 0.105f, 0.095f, 0.065f, 8, 10, p.headCoverR, p.headCoverG, p.headCoverB)
        } else {
            // Sculpted layered hair cap with soft volume & slight front quiff
            body.addEllipsoid(0f, 1.652f, -0.012f, 0.118f, 0.104f, 0.124f, 8, 14, p.headCoverR, p.headCoverG, p.headCoverB)
            body.addEllipsoid(0f, 1.712f, 0.048f, 0.092f, 0.045f, 0.068f, 6, 10, p.headCoverR * 1.12f, p.headCoverG * 1.10f, p.headCoverB * 1.08f)
            // Subtle back nape hair
            body.addEllipsoid(0f, 1.565f, -0.078f, 0.100f, 0.082f, 0.056f, 6, 10, p.headCoverR * 0.88f, p.headCoverG * 0.88f, p.headCoverB * 0.88f)
        }

        // --- Sculpted Tapered Leg (hip pivot at 0,0,0 -> foot sole at -0.86m) ---
        val leg = MeshBuilder()
        // Hip ball joint
        leg.addEllipsoid(0f, -0.02f, 0f, 0.082f, 0.082f, 0.082f, 6, 10, p.pantsR, p.pantsG, p.pantsB)
        // Tapered thigh
        leg.addCylinderY(0f, -0.40f, 0f, 0.068f, 0.085f, 0.39f, 12, p.pantsR, p.pantsG, p.pantsB)
        // Smooth rounded knee
        leg.addEllipsoid(0f, -0.41f, 0.01f, 0.068f, 0.072f, 0.072f, 6, 10, p.pantsR * 0.94f, p.pantsG * 0.94f, p.pantsB * 0.94f)
        // Tapered lower calf
        leg.addCylinderY(0f, -0.76f, 0f, 0.052f, 0.066f, 0.36f, 12, p.pantsR * 0.96f, p.pantsG * 0.96f, p.pantsB * 0.96f)
        // Subtle cuff/sock band
        leg.addCylinderY(0f, -0.785f, 0f, 0.050f, 0.054f, 0.045f, 10, 0.88f, 0.88f, 0.90f)
        // Contoured sneaker / leather shoe + crisp white outsole
        leg.addEllipsoid(0f, -0.805f, 0.048f, 0.064f, 0.048f, 0.128f, 7, 12, p.shoeR, p.shoeG, p.shoeB)
        leg.addBox(0f, -0.842f, 0.048f, 0.118f, 0.026f, 0.235f, 0.92f, 0.92f, 0.94f)

        // --- Sculpted Tapered Arm (shoulder pivot at 0,0,0 -> hand tip at -0.54m) ---
        val arm = MeshBuilder()
        // Sleeve upper arm
        arm.addCylinderY(0f, -0.25f, 0f, 0.052f, 0.066f, 0.26f, 10, p.topR, p.topG, p.topB)
        // Rounded elbow joint
        arm.addEllipsoid(0f, -0.255f, 0f, 0.054f, 0.054f, 0.054f, 6, 10, p.topR * 0.95f, p.topG * 0.95f, p.topB * 0.95f)
        // Tapered forearm sleeve (with subtle cuff trim)
        arm.addCylinderY(0f, -0.455f, 0.01f, 0.044f, 0.052f, 0.21f, 10, p.topR * 0.98f, p.topG * 0.98f, p.topB * 0.98f)
        arm.addCylinderY(0f, -0.468f, 0.01f, 0.046f, 0.046f, 0.022f, 10, p.topR * 0.78f, p.topG * 0.78f, p.topB * 0.78f)
        // Smooth sculpted hand
        arm.addEllipsoid(0f, -0.515f, 0.015f, 0.040f, 0.055f, 0.032f, 6, 10, p.skinR, p.skinG, p.skinB)

        return PedestrianParts(
            bodyMesh = body.build(),
            legMesh = leg.build(),
            armMesh = arm.build(),
            heightScale = p.heightScale,
        )
    }

    /**
     * Hero Iranian street-racer driver standing next to the player's car on the Home screen.
     * Features a charcoal-navy racing jacket with turquoise & saffron stripes, aviator sunglasses,
     * sculpted swept-back hair, leather belt, and clean sneakers.
     */
    fun buildHeroDriver(): PedestrianParts {
        val body = MeshBuilder()
        val jR = 0.14f; val jG = 0.17f; val jB = 0.24f // Dark racing jacket
        val tR = 0.04f; val tG = 0.78f; val tB = 0.72f // Persian Firoozeh racing stripe
        val gR = 0.96f; val gG = 0.76f; val gB = 0.20f // Saffron gold accent
        val pR = 0.12f; val pG = 0.14f; val pB = 0.20f // Slim dark denim
        val shR = 0.92f; val shG = 0.92f; val shB = 0.95f
        val skR = 0.85f; val skG = 0.66f; val skB = 0.52f
        val hR = 0.11f; val hG = 0.08f; val hB = 0.07f

        // Pelvis & leather belt
        body.addEllipsoid(0f, 0.88f, 0f, 0.19f, 0.115f, 0.125f, 8, 12, pR, pG, pB)
        body.addCylinderY(0f, 0.93f, 0f, 0.176f, 0.172f, 0.052f, 12, 0.12f, 0.09f, 0.07f)
        body.addBox(0f, 0.956f, 0.168f, 0.068f, 0.045f, 0.022f, 0.92f, 0.76f, 0.28f)

        // Athletic sculpted racing jacket torso + high racing collar
        body.addCylinderY(0f, 0.95f, 0f, 0.17f, 0.205f, 0.23f, 14, jR, jG, jB)
        body.addEllipsoid(0f, 1.25f, 0f, 0.245f, 0.20f, 0.15f, 10, 14, jR, jG, jB)
        body.addCylinderY(0f, 1.38f, 0f, 0.116f, 0.102f, 0.09f, 12, jR * 0.85f, jG * 0.85f, jB * 0.85f)

        // Crisp white inner tee + racing chest stripes (turquoise & saffron gold!)
        body.addEllipsoid(0f, 1.25f, 0.102f, 0.072f, 0.168f, 0.065f, 8, 10, 0.94f, 0.95f, 0.97f)
        body.addBox(-0.10f, 1.24f, 0.132f, 0.036f, 0.34f, 0.026f, tR, tG, tB, 0.25f)
        body.addBox(0.10f, 1.24f, 0.132f, 0.036f, 0.34f, 0.026f, tR, tG, tB, 0.25f)
        body.addBox(-0.132f, 1.29f, 0.128f, 0.018f, 0.24f, 0.022f, gR, gG, gB, 0.22f)
        body.addBox(0.132f, 1.29f, 0.128f, 0.018f, 0.24f, 0.022f, gR, gG, gB, 0.22f)
        // Turquoise shoulder stripe panels
        body.addEllipsoid(-0.245f, 1.36f, 0f, 0.082f, 0.082f, 0.082f, 8, 10, jR, jG, jB)
        body.addEllipsoid(0.245f, 1.36f, 0f, 0.082f, 0.082f, 0.082f, 8, 10, jR, jG, jB)
        body.addBox(-0.22f, 1.405f, 0f, 0.07f, 0.026f, 0.09f, tR, tG, tB, 0.25f)
        body.addBox(0.22f, 1.405f, 0f, 0.07f, 0.026f, 0.09f, tR, tG, tB, 0.25f)

        // Neck & sculpted head
        body.addCylinderY(0f, 1.42f, 0f, 0.062f, 0.058f, 0.11f, 10, skR * 0.94f, skG * 0.94f, skB * 0.94f)
        body.addEllipsoid(0f, 1.60f, 0.01f, 0.112f, 0.138f, 0.118f, 10, 14, skR, skG, skB)
        body.addEllipsoid(0f, 1.585f, 0.126f, 0.022f, 0.032f, 0.024f, 6, 8, skR * 0.95f, skG * 0.93f, skB * 0.91f)
        body.addEllipsoid(-0.112f, 1.595f, 0f, 0.020f, 0.034f, 0.024f, 6, 8, skR * 0.92f, skG * 0.90f, skB * 0.88f)
        body.addEllipsoid(0.112f, 1.595f, 0f, 0.020f, 0.034f, 0.024f, 6, 8, skR * 0.92f, skG * 0.90f, skB * 0.88f)

        // Stylish dark aviator sunglasses with golden rim bridge
        body.addEllipsoid(-0.046f, 1.612f, 0.114f, 0.036f, 0.026f, 0.014f, 6, 10, 0.06f, 0.08f, 0.12f, 0.12f)
        body.addEllipsoid(0.046f, 1.612f, 0.114f, 0.036f, 0.026f, 0.014f, 6, 10, 0.06f, 0.08f, 0.12f, 0.12f)
        body.addBox(0f, 1.622f, 0.120f, 0.165f, 0.010f, 0.010f, 0.92f, 0.76f, 0.28f, 0.20f)
        // Subtle smile & clean short beard shadow
        body.addEllipsoid(0f, 1.518f, 0.080f, 0.086f, 0.044f, 0.056f, 6, 10, 0.16f, 0.12f, 0.10f)
        body.addBox(0f, 1.540f, 0.114f, 0.042f, 0.010f, 0.010f, 0.72f, 0.44f, 0.38f)

        // Swept-back modern hair
        body.addEllipsoid(0f, 1.662f, -0.010f, 0.120f, 0.104f, 0.126f, 8, 14, hR, hG, hB)
        body.addEllipsoid(0f, 1.720f, 0.050f, 0.095f, 0.048f, 0.072f, 6, 10, hR * 1.15f, hG * 1.12f, hB * 1.10f)
        body.addEllipsoid(0f, 1.572f, -0.080f, 0.102f, 0.084f, 0.056f, 6, 10, hR * 0.9f, hG * 0.9f, hB * 0.9f)

        // Tapered dark denim legs & crisp white sneakers
        val leg = MeshBuilder()
        leg.addEllipsoid(0f, -0.02f, 0f, 0.085f, 0.085f, 0.085f, 6, 10, pR, pG, pB)
        leg.addCylinderY(0f, -0.40f, 0f, 0.070f, 0.088f, 0.39f, 12, pR, pG, pB)
        leg.addEllipsoid(0f, -0.41f, 0.01f, 0.070f, 0.074f, 0.074f, 6, 10, pR * 0.94f, pG * 0.94f, pB * 0.94f)
        leg.addCylinderY(0f, -0.76f, 0f, 0.054f, 0.068f, 0.36f, 12, pR * 0.96f, pG * 0.96f, pB * 0.96f)
        leg.addEllipsoid(0f, -0.805f, 0.048f, 0.066f, 0.048f, 0.130f, 7, 12, shR, shG, shB)
        leg.addBox(0f, -0.810f, 0.048f, 0.128f, 0.022f, 0.14f, tR, tG, tB, 0.15f)
        leg.addBox(0f, -0.842f, 0.048f, 0.120f, 0.026f, 0.238f, 0.96f, 0.96f, 0.98f)

        // Racing jacket arm with turquoise sleeve trim & sculpted hand
        val arm = MeshBuilder()
        arm.addCylinderY(0f, -0.25f, 0f, 0.054f, 0.068f, 0.26f, 10, jR, jG, jB)
        arm.addEllipsoid(0f, -0.255f, 0f, 0.056f, 0.056f, 0.056f, 6, 10, jR * 0.95f, jG * 0.95f, jB * 0.95f)
        arm.addCylinderY(0f, -0.455f, 0.01f, 0.046f, 0.054f, 0.21f, 10, jR * 0.98f, jG * 0.98f, jB * 0.98f)
        arm.addCylinderY(0f, -0.468f, 0.01f, 0.048f, 0.048f, 0.026f, 10, tR, tG, tB, 0.2f)
        arm.addEllipsoid(0f, -0.515f, 0.015f, 0.041f, 0.056f, 0.032f, 6, 10, skR, skG, skB)

        return PedestrianParts(
            bodyMesh = body.build(),
            legMesh = leg.build(),
            armMesh = arm.build(),
            heightScale = 1.06f,
        )
    }
}
