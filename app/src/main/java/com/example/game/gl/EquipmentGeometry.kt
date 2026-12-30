package com.example.game.gl

import com.example.game.model.EquipmentInstance
import com.example.game.model.EquipmentType

/**
 * Renders ALL 6 hitchable Indian farming implements:
 *  1. Small Rotavator
 *  2. Large Rotavator
 *  3. 9-Tine Cultivator
 *  4. MB Plough (3-bottom mouldboard)
 *  5. Tractor Trolley (Punjabi painted hydraulic tipper trailer)
 *  6. Water Tanker (glossy spray tanker with rear ladder & spray bar)
 */
class EquipmentGeometry(
    private val box: Mesh,
    private val cyl: Mesh,
    private val sphere: Mesh,
    private val trailerTyre: Mesh,
    private val textures: ProceduralTextures,
) {
    private val trolleyMat = Material(1f, 1f, 1f, metallic = 0.22f, roughness = 0.45f, textureId = textures.trolleyTex)

    fun draw(ctx: DrawContext, eq: EquipmentInstance, blinkOn: Boolean, headlightsOn: Boolean) {
        ctx.push()
        ctx.translate(eq.x, eq.liftHeight, eq.z)
        ctx.rotateY(Math.toDegrees(eq.yaw.toDouble()).toFloat())

        when (eq.type) {
            EquipmentType.SMALL_ROTAVATOR -> drawRotavator(ctx, width = 2.6f, color = Material.IMPLEMENT_RED, rotorAngle = eq.rotorAngle)
            EquipmentType.LARGE_ROTAVATOR -> drawRotavator(ctx, width = 4.2f, color = Material.NH_BLUE, rotorAngle = eq.rotorAngle)
            EquipmentType.CULTIVATOR -> drawCultivator(ctx)
            EquipmentType.PLOUGH -> drawPlough(ctx)
            EquipmentType.TRACTOR_TROLLEY -> drawTrolley(ctx, eq, blinkOn, headlightsOn)
            EquipmentType.WATER_TANKER -> drawWaterTanker(ctx, eq, blinkOn, headlightsOn)
        }
        ctx.pop()
    }

    private fun drawRotavator(ctx: DrawContext, width: Float, color: Material, rotorAngle: Float) {
        // Curved heavy sheet-metal hood deck
        ctx.push(); ctx.translate(0f, 0.56f, 0f); ctx.scale(width, 0.20f, 0.78f); ctx.draw(box, color); ctx.pop()
        // Rear hinged leveling trailing flap
        ctx.push(); ctx.translate(0f, 0.34f, -0.46f); ctx.rotateX(-28f); ctx.scale(width - 0.08f, 0.42f, 0.05f); ctx.draw(box, color); ctx.pop()
        // Side drive plates & gear chain box
        for (side in listOf(-1f, 1f)) {
            ctx.push(); ctx.translate(side * width * 0.5f, 0.34f, 0f); ctx.scale(0.08f, 0.52f, 0.80f); ctx.draw(box, Material.CAST_IRON); ctx.pop()
            // Skid shoe runners
            ctx.push(); ctx.translate(side * (width * 0.48f), 0.06f, 0f); ctx.scale(0.10f, 0.06f, 0.90f); ctx.draw(box, Material.STEEL); ctx.pop()
        }
        // Top gearbox + PTO drive input cone
        ctx.push(); ctx.translate(0f, 0.84f, 0.05f); ctx.scale(0.38f, 0.36f, 0.42f); ctx.draw(box, Material.CAST_IRON); ctx.pop()
        // A-frame 3-point hitch tower
        for (side in listOf(-1f, 1f)) {
            ctx.push(); ctx.translate(side * 0.34f, 0.84f, 0.34f); ctx.rotateZ(side * 22f); ctx.scale(0.07f, 0.56f, 0.07f); ctx.draw(box, Material.IMPLEMENT_YELLOW); ctx.pop()
        }
        // Yellow PTO shaft extending forward toward tractor
        ctx.push(); ctx.translate(0f, 0.78f, 0.54f); ctx.rotateX(90f); ctx.scale(0.08f, 0.72f, 0.08f); ctx.draw(cyl, Material.IMPLEMENT_YELLOW); ctx.pop()
        // Spinning rotor shaft & curved L-blades
        ctx.push()
        ctx.translate(0f, 0.24f, -0.02f)
        ctx.rotateX(rotorAngle)
        ctx.push(); ctx.rotateZ(90f); ctx.scale(0.12f, width - 0.12f, 0.12f); ctx.draw(cyl, Material.STEEL); ctx.pop()
        val discs = (width / 0.36f).toInt().coerceIn(5, 11)
        for (d in 0 until discs) {
            val dx = -width * 0.44f + (d.toFloat() / (discs - 1)) * (width * 0.88f)
            for (b in 0 until 4) {
                ctx.push()
                ctx.translate(dx, 0f, 0f)
                ctx.rotateX(b * 90f + d * 24f)
                ctx.translate(0f, 0.18f, 0f)
                ctx.scale(0.04f, 0.24f, 0.08f)
                ctx.draw(box, Material.STEEL)
                ctx.pop()
            }
        }
        ctx.pop()
    }

    private fun drawCultivator(ctx: DrawContext) {
        val width = 3.5f
        // Dual heavy square steel toolbar beams
        ctx.push(); ctx.translate(0f, 0.62f, 0.18f); ctx.scale(width, 0.10f, 0.10f); ctx.draw(box, Material.IMPLEMENT_YELLOW); ctx.pop()
        ctx.push(); ctx.translate(0f, 0.62f, -0.32f); ctx.scale(width, 0.10f, 0.10f); ctx.draw(box, Material.IMPLEMENT_YELLOW); ctx.pop()
        // Cross braces
        for (side in listOf(-1.6f, -0.55f, 0.55f, 1.6f)) {
            ctx.push(); ctx.translate(side, 0.62f, -0.07f); ctx.scale(0.08f, 0.09f, 0.58f); ctx.draw(box, Material.IMPLEMENT_YELLOW); ctx.pop()
        }
        // 3-point hitch A-frame tower
        for (side in listOf(-1f, 1f)) {
            ctx.push(); ctx.translate(side * 0.32f, 0.92f, 0.28f); ctx.rotateZ(side * 24f); ctx.scale(0.07f, 0.64f, 0.07f); ctx.draw(box, Material.IMPLEMENT_YELLOW); ctx.pop()
        }
        // 9 curved spring-loaded duck-foot tines (5 rear, 4 front)
        for (i in 0 until 5) {
            val x = -1.52f + i * 0.76f
            drawTine(ctx, x, -0.32f)
        }
        for (i in 0 until 4) {
            val x = -1.14f + i * 0.76f
            drawTine(ctx, x, 0.18f)
        }
    }

    private fun drawTine(ctx: DrawContext, x: Float, z: Float) {
        ctx.push()
        ctx.translate(x, 0.36f, z)
        // Coil spring
        ctx.push(); ctx.translate(0f, 0.28f, 0.08f); ctx.scale(0.11f, 0.18f, 0.11f); ctx.draw(cyl, Material.CAST_IRON); ctx.pop()
        // Curved steel shank
        ctx.push(); ctx.translate(0f, -0.04f, -0.02f); ctx.rotateX(22f); ctx.scale(0.06f, 0.58f, 0.09f); ctx.draw(box, Material.CAST_IRON); ctx.pop()
        // Sharp forged duck-foot shovel blade
        ctx.push(); ctx.translate(0f, -0.28f, 0.12f); ctx.rotateX(-35f); ctx.scale(0.18f, 0.04f, 0.26f); ctx.draw(box, Material.STEEL); ctx.pop()
        ctx.pop()
    }

    private fun drawPlough(ctx: DrawContext) {
        // Heavy diagonal forged steel main beam
        ctx.push(); ctx.translate(0f, 0.72f, -0.10f); ctx.rotateY(-32f); ctx.scale(0.16f, 0.16f, 2.35f); ctx.draw(box, Material.NH_BLUE); ctx.pop()
        // Front headstock tower
        ctx.push(); ctx.translate(0f, 0.88f, 0.62f); ctx.scale(0.76f, 0.54f, 0.10f); ctx.draw(box, Material.NH_BLUE_DARK); ctx.pop()
        // 3 heavy mouldboard bottom shares staggered diagonally
        for (i in 0 until 3) {
            val ox = -0.58f + i * 0.58f
            val oz = 0.40f - i * 0.58f
            ctx.push()
            ctx.translate(ox, 0.38f, oz)
            // Vertical frog leg
            ctx.push(); ctx.translate(0f, 0.18f, 0f); ctx.scale(0.09f, 0.56f, 0.18f); ctx.draw(box, Material.IMPLEMENT_ORANGE); ctx.pop()
            // Curved mouldboard wing
            ctx.push(); ctx.translate(0.16f, -0.08f, -0.06f); ctx.rotateY(-38f); ctx.rotateX(-18f); ctx.scale(0.46f, 0.30f, 0.06f); ctx.draw(box, Material.STEEL); ctx.pop()
            // Hardened share point slicing soil
            ctx.push(); ctx.translate(0.04f, -0.22f, 0.18f); ctx.rotateY(-30f); ctx.scale(0.24f, 0.05f, 0.34f); ctx.draw(box, Material.CHROME); ctx.pop()
            ctx.pop()
        }
        // Rear landside guide wheel
        ctx.push(); ctx.translate(-0.78f, 0.24f, -0.82f); ctx.rotateZ(90f); ctx.scale(0.44f, 0.14f, 0.44f); ctx.draw(cyl, Material.CAST_IRON); ctx.pop()
    }

    private fun drawTrolley(ctx: DrawContext, eq: EquipmentInstance, blinkOn: Boolean, headlightsOn: Boolean) {
        // Long steel front drawbar hitch arm reaching tractor rear pin
        ctx.push(); ctx.translate(0f, 0.56f, 2.05f); ctx.scale(0.14f, 0.12f, 1.45f); ctx.draw(box, Material.CAST_IRON); ctx.pop()
        // Lower chassis rails
        for (side in listOf(-0.68f, 0.68f)) {
            ctx.push(); ctx.translate(side, 0.64f, -0.10f); ctx.scale(0.14f, 0.18f, 3.45f); ctx.draw(box, Material.CAST_IRON); ctx.pop()
        }
        // Axle + 2 heavy dual-style trolley tyres (grounded at y=0)
        ctx.push(); ctx.translate(0f, 0.52f, -0.35f); ctx.rotateZ(90f); ctx.scale(0.14f, 2.25f, 0.14f); ctx.draw(cyl, Material.CAST_IRON); ctx.pop()
        for (side in listOf(-1f, 1f)) {
            ctx.push()
            ctx.translate(side * 1.12f, 0.52f, -0.35f)
            ctx.rotateX(eq.wheelAngle)
            ctx.draw(trailerTyre, Material.RUBBER_TYRE)
            ctx.push(); ctx.rotateZ(90f); ctx.scale(0.60f, 0.28f, 0.60f); ctx.draw(cyl, Material.IMPLEMENT_YELLOW); ctx.pop()
            ctx.pop()
        }
        // Hydraulic tipping piston rod
        val pistonLen = 0.60f + (eq.tipAngle / 42f) * 1.05f
        ctx.push(); ctx.translate(0f, 0.68f + pistonLen * 0.45f, 0.35f); ctx.scale(0.10f, pistonLen, 0.10f); ctx.draw(cyl, Material.CHROME); ctx.pop()

        // Tipping Punjabi painted bed pivots at rear axle hinge!
        ctx.push()
        ctx.translate(0f, 0.78f, -1.55f)
        ctx.rotateX(-eq.tipAngle)
        ctx.translate(0f, 0f, 1.55f)
        // Bed floor
        ctx.push(); ctx.translate(0f, 0.08f, 0f); ctx.scale(2.14f, 0.14f, 3.55f); ctx.draw(box, Material.TROLLEY_GREEN); ctx.pop()
        // Side Punjabi painted walls
        for (side in listOf(-1f, 1f)) {
            ctx.push(); ctx.translate(side * 1.04f, 0.66f, 0f); ctx.scale(0.10f, 1.08f, 3.55f); ctx.draw(box, trolleyMat); ctx.pop()
        }
        // Front headboard + rear tailgate
        ctx.push(); ctx.translate(0f, 0.66f, 1.74f); ctx.scale(2.14f, 1.08f, 0.10f); ctx.draw(box, trolleyMat); ctx.pop()
        ctx.push(); ctx.translate(0f, 0.66f, -1.74f); ctx.scale(2.14f, 1.08f, 0.10f); ctx.draw(box, trolleyMat); ctx.pop()
        // Rear reflectors & brake lights
        val tailMat = if (headlightsOn || blinkOn) Material.TAILLIGHT_ON else Material.TAILLIGHT_OFF
        for (side in listOf(-0.82f, 0.82f)) {
            ctx.push(); ctx.translate(side, 0.18f, -1.80f); ctx.scale(0.24f, 0.09f, 0.04f); ctx.draw(box, tailMat); ctx.pop()
        }
        // Golden harvest wheat/grain cargo pile inside trolley!
        ctx.push(); ctx.translate(0f, 0.82f, 0f); ctx.scale(1.90f, 0.56f, 3.25f); ctx.draw(box, Material.HAY_GOLD); ctx.pop()
        ctx.pop()
    }

    private fun drawWaterTanker(ctx: DrawContext, eq: EquipmentInstance, blinkOn: Boolean, headlightsOn: Boolean) {
        // Drawbar hitch arm
        ctx.push(); ctx.translate(0f, 0.56f, 1.98f); ctx.scale(0.14f, 0.12f, 1.45f); ctx.draw(box, Material.CAST_IRON); ctx.pop()
        // Chassis steel frame
        ctx.push(); ctx.translate(0f, 0.64f, -0.05f); ctx.scale(1.52f, 0.16f, 3.25f); ctx.draw(box, Material.NH_BLUE_DARK); ctx.pop()
        // Axle & wheels
        for (side in listOf(-1f, 1f)) {
            ctx.push()
            ctx.translate(side * 1.06f, 0.52f, -0.25f)
            ctx.rotateX(eq.wheelAngle)
            ctx.draw(trailerTyre, Material.RUBBER_TYRE)
            ctx.push(); ctx.rotateZ(90f); ctx.scale(0.60f, 0.28f, 0.60f); ctx.draw(cyl, Material.RIM_WHITE); ctx.pop()
            ctx.pop()
        }
        // Glossy cylindrical water tank + domed ends
        ctx.push()
        ctx.translate(0f, 1.42f, -0.05f)
        ctx.push(); ctx.rotateX(90f); ctx.scale(1.62f, 3.05f, 1.42f); ctx.draw(cyl, Material.TANKER_SILVER); ctx.pop()
        // Front & rear glossy New Holland blue end caps
        ctx.push(); ctx.translate(0f, 0f, 1.52f); ctx.scale(0.81f, 0.71f, 0.28f); ctx.draw(sphere, Material.NH_BLUE); ctx.pop()
        ctx.push(); ctx.translate(0f, 0f, -1.52f); ctx.scale(0.81f, 0.71f, 0.28f); ctx.draw(sphere, Material.NH_BLUE); ctx.pop()
        // Decorative blue band straps around tank
        for (bz in listOf(-0.95f, 0f, 0.95f)) {
            ctx.push(); ctx.translate(0f, 0f, bz); ctx.rotateX(90f); ctx.scale(1.66f, 0.16f, 1.46f); ctx.draw(cyl, Material.NH_BLUE); ctx.pop()
        }
        // Top manhole dome & hatch
        ctx.push(); ctx.translate(0f, 0.76f, 0.15f); ctx.scale(0.46f, 0.18f, 0.46f); ctx.draw(cyl, Material.NH_BLUE_DARK); ctx.pop()
        ctx.pop()
        // Rear chrome access ladder
        for (side in listOf(-0.22f, 0.22f)) {
            ctx.push(); ctx.translate(side, 1.38f, -1.86f); ctx.scale(0.035f, 1.28f, 0.035f); ctx.draw(box, Material.CHROME); ctx.pop()
        }
        for (r in 0 until 5) {
            ctx.push(); ctx.translate(0f, 0.90f + r * 0.24f, -1.86f); ctx.scale(0.46f, 0.03f, 0.03f); ctx.draw(box, Material.CHROME); ctx.pop()
        }
        // Rear wide water spray bar pipe + glowing nozzle indicator
        ctx.push(); ctx.translate(0f, 0.56f, -1.88f); ctx.rotateZ(90f); ctx.scale(0.09f, 2.55f, 0.09f); ctx.draw(cyl, Material.CHROME); ctx.pop()
        val sprayMat = if (eq.sprayActive) Material.LED_BLUE_ON else Material.STEEL
        for (nx in listOf(-1.0f, -0.5f, 0f, 0.5f, 1.0f)) {
            ctx.push(); ctx.translate(nx, 0.50f, -1.94f); ctx.scale(0.06f, 0.08f, 0.06f); ctx.draw(cyl, sprayMat); ctx.pop()
        }
        val tailMat = if (headlightsOn || blinkOn) Material.TAILLIGHT_ON else Material.TAILLIGHT_OFF
        for (side in listOf(-0.62f, 0.62f)) {
            ctx.push(); ctx.translate(side, 0.64f, -1.70f); ctx.scale(0.18f, 0.08f, 0.04f); ctx.draw(box, tailMat); ctx.pop()
        }
    }
}
