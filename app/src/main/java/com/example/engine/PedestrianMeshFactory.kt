package com.example.engine

/**
 * Low-poly articulated 3D pedestrian meshes for lively Iranian sidewalks.
 * Body parts are split (body + leftLeg + rightLeg + leftArm + rightArm) so GameRenderer
 * can animate realistic walking strides around hip & shoulder pivots every frame!
 */
object PedestrianMeshFactory {

    data class OutfitPalette(
        val topR: Float, val topG: Float, val topB: Float,
        val pantsR: Float, val pantsG: Float, val pantsB: Float,
        val headCoverR: Float, val headCoverG: Float, val headCoverB: Float,
        val isHijab: Boolean,
    )

    data class PedestrianParts(
        val bodyMesh: GpuMesh,
        val legMesh: GpuMesh,
        val armMesh: GpuMesh,
    )

    val outfits = listOf(
        // Navy manteau & turquoise scarf
        OutfitPalette(0.14f, 0.22f, 0.38f, 0.12f, 0.14f, 0.18f, 0.05f, 0.62f, 0.58f, isHijab = true),
        // Cream shirt & charcoal jeans
        OutfitPalette(0.88f, 0.84f, 0.76f, 0.18f, 0.22f, 0.28f, 0.16f, 0.12f, 0.10f, isHijab = false),
        // Maroon jacket & dark trousers
        OutfitPalette(0.58f, 0.16f, 0.20f, 0.15f, 0.16f, 0.20f, 0.12f, 0.10f, 0.10f, isHijab = false),
        // Olive manteau & saffron scarf
        OutfitPalette(0.28f, 0.36f, 0.24f, 0.14f, 0.16f, 0.18f, 0.90f, 0.68f, 0.16f, isHijab = true),
        // Sky blue shirt & khaki pants
        OutfitPalette(0.24f, 0.50f, 0.78f, 0.56f, 0.48f, 0.34f, 0.14f, 0.11f, 0.09f, isHijab = false),
    )

    fun buildPedestrian(palette: OutfitPalette): PedestrianParts {
        val skinR = 0.84f; val skinG = 0.66f; val skinB = 0.52f

        val body = MeshBuilder()
        // Torso centered above hip pivot (hip at y = 0.86m)
        body.addBox(0f, 1.16f, 0f, 0.40f, 0.56f, 0.24f, palette.topR, palette.topG, palette.topB)
        if (palette.isHijab) {
            // Flowing manteau lower coat skirt
            body.addBox(0f, 0.76f, 0f, 0.44f, 0.34f, 0.28f, palette.topR * 0.92f, palette.topG * 0.92f, palette.topB * 0.92f)
        }
        // Neck & head
        body.addCylinderY(0f, 1.44f, 0f, 0.07f, 0.065f, 0.10f, 8, skinR, skinG, skinB)
        body.addCylinderY(0f, 1.54f, 0f, 0.145f, 0.135f, 0.25f, 12, skinR, skinG, skinB)
        // Hair or scarf dome
        body.addCylinderY(0f, 1.72f, 0f, 0.155f, 0.11f, 0.11f, 12, palette.headCoverR, palette.headCoverG, palette.headCoverB)
        if (palette.isHijab) {
            // Back/side scarf drape
            body.addBox(0f, 1.58f, -0.06f, 0.32f, 0.28f, 0.18f, palette.headCoverR, palette.headCoverG, palette.headCoverB)
        }

        // Single leg mesh centered with hip pivot at (0, 0, 0) extending downward to -0.84m
        val leg = MeshBuilder()
        leg.addBox(0f, -0.38f, 0f, 0.15f, 0.76f, 0.16f, palette.pantsR, palette.pantsG, palette.pantsB)
        // Shoe
        leg.addBox(0f, -0.80f, 0.05f, 0.15f, 0.10f, 0.24f, 0.10f, 0.10f, 0.12f)

        // Single arm mesh centered with shoulder pivot at (0, 0, 0) extending downward to -0.52m
        val arm = MeshBuilder()
        arm.addBox(0f, -0.22f, 0f, 0.12f, 0.44f, 0.13f, palette.topR, palette.topG, palette.topB)
        arm.addBox(0f, -0.49f, 0f, 0.10f, 0.12f, 0.11f, skinR, skinG, skinB)

        return PedestrianParts(
            bodyMesh = body.build(),
            legMesh = leg.build(),
            armMesh = arm.build(),
        )
    }
}
