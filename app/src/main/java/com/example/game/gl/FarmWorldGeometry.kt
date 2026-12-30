package com.example.game.gl

import kotlin.math.sin

/**
 * Renders the Indian Punjab agricultural farm world surroundings:
 *  - Sculpted Neem / Eucalyptus trees gently swaying in the breeze
 *  - Brick/whitewashed Punjabi Tubewell pump house with water tank & water trough
 *  - Wooden farm fencing posts & stacked golden hay bales
 *  - Pulsing 3D hitch marker ring over nearby connectable equipment
 */
class FarmWorldGeometry(
    private val box: Mesh,
    private val cyl: Mesh,
    private val sphere: Mesh,
    private val ringMesh: Mesh,
) {
    private data class TreePlacement(val x: Float, val z: Float, val scale: Float, val isTall: Boolean, val phase: Float)

    private val trees = listOf(
        // Scenic clusters surrounding the Punjab agricultural field (outside main plot ±28m)
        TreePlacement(-36f, -24f, 1.25f, false, 0.1f),
        TreePlacement(-38f, -8f, 1.45f, true, 0.9f),
        TreePlacement(-35f, 12f, 1.15f, false, 1.7f),
        TreePlacement(-39f, 28f, 1.35f, true, 2.3f),
        TreePlacement(36f, -26f, 1.30f, false, 0.4f),
        TreePlacement(39f, -4f, 1.50f, true, 1.2f),
        TreePlacement(36f, 16f, 1.20f, false, 2.0f),
        TreePlacement(38f, 34f, 1.40f, true, 2.8f),
        TreePlacement(-24f, -38f, 1.35f, true, 0.6f),
        TreePlacement(-6f, -39f, 1.25f, false, 1.5f),
        TreePlacement(14f, -37f, 1.45f, true, 2.1f),
        TreePlacement(28f, -39f, 1.20f, false, 3.0f),
        // Distant framing treeline
        TreePlacement(-52f, -44f, 1.7f, true, 0.3f),
        TreePlacement(-18f, -58f, 1.6f, false, 1.1f),
        TreePlacement(20f, -56f, 1.8f, true, 1.9f),
        TreePlacement(54f, -42f, 1.55f, false, 2.6f),
        TreePlacement(-56f, 6f, 1.5f, false, 0.7f),
        TreePlacement(56f, 4f, 1.65f, true, 1.4f),
        TreePlacement(-48f, 48f, 1.5f, true, 2.2f),
        TreePlacement(48f, 48f, 1.4f, false, 2.9f),
    )

    private val hayBales = listOf(
        Triple(22f, 36f, 0f), Triple(24.2f, 36f, 6f), Triple(23.1f, 37.6f, -4f),
        Triple(22.5f, 36.2f, 12f), // stacked handled below
    )

    fun draw(ctx: DrawContext, timeSec: Float, highDetailTrees: Boolean) {
        // 1. Classic Punjabi Tubewell Pump House (`Kotha`) with water tank
        drawTubewellHouse(ctx, x = -22f, z = 36f)

        // 2. Stacked Golden Hay Bales beside staging yard
        drawHayCluster(ctx, baseX = 22f, baseZ = 36f)

        // 3. Wooden Farm Boundary Posts framing the staging entrance
        drawFenceLine(ctx)

        // 4. Sculpted Indian Neem & Eucalyptus Trees
        val treeCount = if (highDetailTrees) trees.size else 12
        for (i in 0 until treeCount) {
            val t = trees[i]
            drawTree(ctx, t.x, t.z, t.scale, t.isTall, timeSec, t.phase)
        }
    }

    private fun drawTubewellHouse(ctx: DrawContext, x: Float, z: Float) {
        ctx.push()
        ctx.translate(x, 0f, z)
        // Concrete foundation plinth
        ctx.push(); ctx.translate(0f, 0.18f, 0f); ctx.scale(5.6f, 0.36f, 4.8f); ctx.draw(box, Material.WHITEWASH); ctx.pop()
        // Whitewashed brick pump house walls
        ctx.push(); ctx.translate(0f, 1.75f, 0f); ctx.scale(4.6f, 2.85f, 3.8f); ctx.draw(box, Material.WHITEWASH); ctx.pop()
        // Exposed terracotta brick lower dado border
        ctx.push(); ctx.translate(0f, 0.85f, 0f); ctx.scale(4.68f, 1.05f, 3.88f); ctx.draw(box, Material.BRICK_WALL); ctx.pop()
        // Roof slab & parapet rim
        ctx.push(); ctx.translate(0f, 3.24f, 0f); ctx.scale(5.0f, 0.24f, 4.2f); ctx.draw(box, Material.WHITEWASH); ctx.pop()
        ctx.push(); ctx.translate(0f, 3.50f, 2.0f); ctx.scale(5.0f, 0.36f, 0.20f); ctx.draw(box, Material.BRICK_WALL); ctx.pop()
        ctx.push(); ctx.translate(0f, 3.50f, -2.0f); ctx.scale(5.0f, 0.36f, 0.20f); ctx.draw(box, Material.BRICK_WALL); ctx.pop()
        // Classic Punjabi royal-blue wooden door
        ctx.push(); ctx.translate(0f, 1.38f, -1.92f); ctx.scale(1.15f, 2.05f, 0.08f); ctx.draw(box, Material.NH_BLUE); ctx.pop()
        // Window shutter
        ctx.push(); ctx.translate(1.45f, 1.95f, -1.92f); ctx.scale(0.85f, 0.85f, 0.08f); ctx.draw(box, Material.NH_BLUE_DARK); ctx.pop()
        // Outdoor concrete irrigation water tank (`Haudhi`) + glossy water surface
        ctx.push(); ctx.translate(3.9f, 0.65f, 0f); ctx.scale(2.6f, 1.25f, 2.6f); ctx.draw(box, Material.BRICK_WALL); ctx.pop()
        ctx.push(); ctx.translate(3.9f, 1.18f, 0f); ctx.scale(2.2f, 0.14f, 2.2f); ctx.draw(box, Material.WATER_BLUE); ctx.pop()
        // Steel water discharge pipe into trough
        ctx.push(); ctx.translate(2.7f, 1.55f, 0f); ctx.rotateZ(90f); ctx.scale(0.16f, 1.25f, 0.16f); ctx.draw(cyl, Material.CHROME); ctx.pop()
        ctx.pop()
    }

    private fun drawHayCluster(ctx: DrawContext, baseX: Float, baseZ: Float) {
        ctx.push()
        ctx.translate(baseX, 0f, baseZ)
        for ((ix, oz, rot) in listOf(Triple(-1.1f, 0f, 4f), Triple(1.1f, 0.2f, -8f), Triple(0f, -1.6f, 2f))) {
            ctx.push()
            ctx.translate(ix, 0.68f, oz)
            ctx.rotateY(rot)
            ctx.rotateZ(90f)
            ctx.scale(1.36f, 1.68f, 1.36f)
            ctx.draw(cyl, Material.HAY_GOLD)
            ctx.pop()
        }
        // Top bale
        ctx.push()
        ctx.translate(0f, 1.85f, -0.3f)
        ctx.rotateY(14f)
        ctx.rotateZ(90f)
        ctx.scale(1.30f, 1.62f, 1.30f)
        ctx.draw(cyl, Material.HAY_GOLD)
        ctx.pop()
        ctx.pop()
    }

    private fun drawFenceLine(ctx: DrawContext) {
        val postXs = listOf(-28f, -23f, -18f, -13f, -8f, 8f, 13f, 18f, 23f, 28f)
        for (px in postXs) {
            ctx.push(); ctx.translate(px, 0.56f, 29.8f); ctx.scale(0.16f, 1.12f, 0.16f); ctx.draw(box, Material.WOOD_POST); ctx.pop()
        }
        // Horizontal wooden fence rails flanking entry road
        ctx.push(); ctx.translate(-18f, 0.85f, 29.8f); ctx.scale(20f, 0.08f, 0.08f); ctx.draw(box, Material.WOOD_POST); ctx.pop()
        ctx.push(); ctx.translate(18f, 0.85f, 29.8f); ctx.scale(20f, 0.08f, 0.08f); ctx.draw(box, Material.WOOD_POST); ctx.pop()
    }

    private fun drawTree(ctx: DrawContext, x: Float, z: Float, scale: Float, isTall: Boolean, timeSec: Float, phase: Float) {
        val sway = sin(timeSec * 1.1f + phase) * 1.8f
        ctx.push()
        ctx.translate(x, 0f, z)
        ctx.scale(scale, scale, scale)
        if (isTall) {
            // Tall slender Eucalyptus / Safeda tree common on Punjab farmland bunds
            ctx.push(); ctx.translate(0f, 4.2f, 0f); ctx.scale(0.46f, 8.6f, 0.46f); ctx.draw(cyl, Material.TRUNK_BARK); ctx.pop()
            ctx.push(); ctx.translate(0f, 8.4f, 0f); ctx.rotateZ(sway)
            ctx.push(); ctx.scale(1.85f, 2.85f, 1.85f); ctx.draw(sphere, Material.FOLIAGE_DEEP); ctx.pop()
            ctx.push(); ctx.translate(0.55f, 1.2f, 0.35f); ctx.scale(1.35f, 2.1f, 1.35f); ctx.draw(sphere, Material.FOLIAGE_WARM); ctx.pop()
            ctx.push(); ctx.translate(-0.45f, 1.8f, -0.25f); ctx.scale(1.2f, 1.75f, 1.2f); ctx.draw(sphere, Material.FOLIAGE_DEEP); ctx.pop()
            ctx.pop()
        } else {
            // Broad shady Indian Neem / Peepal tree
            ctx.push(); ctx.translate(0f, 2.4f, 0f); ctx.scale(0.68f, 4.8f, 0.68f); ctx.draw(cyl, Material.TRUNK_BARK); ctx.pop()
            // Angled branches
            ctx.push(); ctx.translate(0.8f, 4.2f, 0.2f); ctx.rotateZ(-34f); ctx.scale(0.32f, 2.4f, 0.32f); ctx.draw(cyl, Material.TRUNK_BARK); ctx.pop()
            ctx.push(); ctx.translate(-0.8f, 4.1f, -0.3f); ctx.rotateZ(30f); ctx.scale(0.30f, 2.3f, 0.30f); ctx.draw(cyl, Material.TRUNK_BARK); ctx.pop()
            ctx.push(); ctx.translate(0f, 5.2f, 0f); ctx.rotateZ(sway * 0.7f)
            ctx.push(); ctx.scale(2.85f, 1.95f, 2.65f); ctx.draw(sphere, Material.FOLIAGE_DEEP); ctx.pop()
            ctx.push(); ctx.translate(1.45f, -0.25f, 0.5f); ctx.scale(1.85f, 1.45f, 1.85f); ctx.draw(sphere, Material.FOLIAGE_WARM); ctx.pop()
            ctx.push(); ctx.translate(-1.35f, -0.15f, -0.55f); ctx.scale(1.95f, 1.55f, 1.75f); ctx.draw(sphere, Material.FOLIAGE_WARM); ctx.pop()
            ctx.push(); ctx.translate(0.1f, 1.15f, 0.25f); ctx.scale(2.0f, 1.45f, 2.0f); ctx.draw(sphere, Material.FOLIAGE_WARM); ctx.pop()
            ctx.pop()
        }
        ctx.pop()
    }

    /** Pulsing golden target ring hovering on ground under the nearest connectable equipment */
    fun drawHitchMarker(ctx: DrawContext, x: Float, z: Float, timeSec: Float) {
        val pulse = 1.0f + sin(timeSec * 5.0f) * 0.12f
        ctx.push()
        ctx.translate(x, 0.14f, z)
        ctx.scale(2.2f * pulse, 1.0f, 2.2f * pulse)
        ctx.draw(ringMesh, Material(1f, 0.78f, 0.08f, metallic = 0.2f, roughness = 0.25f, emissiveR = 2.4f, emissiveG = 1.8f, emissiveB = 0.15f))
        ctx.pop()
    }
}
