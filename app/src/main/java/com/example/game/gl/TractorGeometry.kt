package com.example.game.gl

import com.example.game.model.Gear
import com.example.game.model.RangeMode
import com.example.game.model.SignalState
import kotlin.math.sin

/**
 * Renders the single hero tractor: NEW HOLLAND 007 (Indian Punjabi modification).
 * Includes authentic sloped blue hood, front grille, chrome bumper, large V-lugged rear tyres,
 * steerable front wheels, tall chrome exhaust with rain flapper cap, scalloped Punjabi umbrella
 * canopy (Chhatri), rear bass sound system with LED rings, suspension driver seat, rotating power
 * steering wheel, animated right-side H-pattern gear levers, chrome mirrors, headlights,
 * tail/brake lights, blinkers, and rear 3-point hydraulic hitch + PTO shaft.
 */
class TractorGeometry(
    private val box: Mesh,
    private val cyl: Mesh,
    private val sphere: Mesh,
    private val steeringRim: Mesh,
    private val speakerRing: Mesh,
    private val hoodMesh: Mesh,
    private val canopyMesh: Mesh,
    private val fenderMesh: Mesh,
    private val rearTyreMesh: Mesh,
    private val frontTyreMesh: Mesh,
    private val textures: ProceduralTextures,
) {
    private val canopyMat = Material(1f, 1f, 1f, metallic = 0.05f, roughness = 0.65f, textureId = textures.canopyTex)
    private val hoodDecalMat = Material(1f, 1f, 1f, metallic = 0.36f, roughness = 0.22f, clearcoat = 0.95f, textureId = textures.hoodSideTex)
    private val grilleMat = Material(1f, 1f, 1f, metallic = 0.45f, roughness = 0.48f, textureId = textures.grilleTex)

    fun draw(
        ctx: DrawContext,
        steerAngleDeg: Float,
        rearWheelAngleDeg: Float,
        frontWheelAngleDeg: Float,
        throttle: Float,
        brake: Float,
        gear: Gear,
        range: RangeMode,
        headlightsOn: Boolean,
        signalState: SignalState,
        blinkOn: Boolean,
        musicOn: Boolean,
        hitchLift: Float,
        ptoAngleDeg: Float,
        timeSec: Float,
        engineRpmNorm: Float,
    ) {
        val vib = sin(timeSec * (26f + engineRpmNorm * 34f)) * (0.0025f + engineRpmNorm * 0.004f)
        val bassPulse = if (musicOn) (0.5f + 0.5f * sin(timeSec * 15.8f)) else 0f

        ctx.push()
        // Subtle chassis diesel idle shake
        ctx.translate(0f, vib, 0f)

        // =====================================================================
        // 1. CHASSIS, CAST-IRON ENGINE BLOCK & AXLES
        // =====================================================================
        // Central engine/transmission spine
        ctx.push(); ctx.translate(0f, 0.80f, 0.22f); ctx.scale(0.62f, 0.56f, 2.35f); ctx.draw(box, Material.CAST_IRON); ctx.pop()
        // Sump / oil pan
        ctx.push(); ctx.translate(0f, 0.52f, 0.72f); ctx.scale(0.46f, 0.26f, 0.95f); ctx.draw(box, Material.CAST_IRON); ctx.pop()
        // Rear differential housing & axle trumpet tubes
        ctx.push(); ctx.translate(0f, 0.82f, -0.92f); ctx.scale(0.76f, 0.58f, 0.72f); ctx.draw(box, Material.NH_BLUE_DARK); ctx.pop()
        ctx.push(); ctx.translate(0f, 0.82f, -0.92f); ctx.rotateZ(90f); ctx.scale(0.32f, 1.88f, 0.32f); ctx.draw(cyl, Material.NH_BLUE_DARK); ctx.pop()
        // Front axle beam & pivot
        ctx.push(); ctx.translate(0f, 0.48f, 1.38f); ctx.scale(1.58f, 0.14f, 0.16f); ctx.draw(box, Material.NH_BLUE_DARK); ctx.pop()
        // Engine side cylinder details & starter/alternator cylinders
        ctx.push(); ctx.translate(0.34f, 0.88f, 0.78f); ctx.rotateZ(90f); ctx.scale(0.20f, 0.16f, 0.20f); ctx.draw(cyl, Material.STEEL); ctx.pop()
        ctx.push(); ctx.translate(-0.34f, 0.85f, 0.65f); ctx.scale(0.14f, 0.28f, 0.78f); ctx.draw(box, Material.NH_BLUE_DARK); ctx.pop()
        // Operator footboard platforms & steps
        for (side in listOf(-1f, 1f)) {
            ctx.push(); ctx.translate(side * 0.58f, 0.58f, -0.18f); ctx.scale(0.44f, 0.05f, 0.76f); ctx.draw(box, Material.NH_BLUE_DARK); ctx.pop()
            ctx.push(); ctx.translate(side * 0.66f, 0.36f, -0.02f); ctx.scale(0.26f, 0.04f, 0.24f); ctx.draw(box, Material.STEEL); ctx.pop()
        }

        // =====================================================================
        // 2. NEW HOLLAND SLOPED BLUE BONNET, GRILLE & "007" SIDE DECALS
        // =====================================================================
        ctx.push()
        ctx.translate(0f, 1.02f, 0.72f)
        ctx.draw(hoodMesh, Material.NH_BLUE)
        // Side silver/gold NEW HOLLAND 007 decal panels
        for (side in listOf(-1f, 1f)) {
            ctx.push()
            ctx.translate(side * 0.432f, 0.28f, 0.04f)
            ctx.rotateY(if (side > 0) 3.5f else -3.5f)
            ctx.scale(0.015f, 0.28f, 1.48f)
            ctx.draw(box, hoodDecalMat)
            ctx.pop()
        }
        // Center top hood ridge chrome trim strip
        ctx.push(); ctx.translate(0f, 0.54f, 0.02f); ctx.rotateX(6.5f); ctx.scale(0.06f, 0.025f, 1.66f); ctx.draw(box, Material.CHROME); ctx.pop()
        // Black honeycomb front radiator grille
        ctx.push(); ctx.translate(0f, 0.22f, 0.965f); ctx.scale(0.58f, 0.34f, 0.03f); ctx.draw(box, grilleMat); ctx.pop()
        // Chrome grille bezel frame
        ctx.push(); ctx.translate(0f, 0.39f, 0.97f); ctx.scale(0.62f, 0.035f, 0.04f); ctx.draw(box, Material.CHROME); ctx.pop()
        ctx.push(); ctx.translate(0f, 0.05f, 0.97f); ctx.scale(0.62f, 0.035f, 0.04f); ctx.draw(box, Material.CHROME); ctx.pop()
        // Gold New Holland nose emblem plate
        ctx.push(); ctx.translate(0f, 0.30f, 0.985f); ctx.scale(0.14f, 0.09f, 0.025f); ctx.draw(box, Material.NH_GOLD); ctx.pop()
        // Classic twin projector headlights + outer side bulbs
        val hlMat = if (headlightsOn) Material.HEADLIGHT_ON else Material.HEADLIGHT_OFF
        for (side in listOf(-1f, 1f)) {
            // Front inset grille headlight
            ctx.push(); ctx.translate(side * 0.22f, 0.30f, 0.975f); ctx.rotateX(90f); ctx.scale(0.12f, 0.04f, 0.10f); ctx.draw(cyl, hlMat); ctx.pop()
            // Classic Punjabi round side auxiliary chrome pod headlight
            ctx.push(); ctx.translate(side * 0.44f, 0.18f, 0.65f); ctx.rotateX(90f); ctx.scale(0.17f, 0.16f, 0.17f); ctx.draw(cyl, Material.CHROME); ctx.pop()
            ctx.push(); ctx.translate(side * 0.44f, 0.18f, 0.72f); ctx.rotateX(90f); ctx.scale(0.14f, 0.04f, 0.14f); ctx.draw(cyl, hlMat); ctx.pop()
        }
        // Bonnet air pre-cleaner mushroom cap
        ctx.push(); ctx.translate(-0.22f, 0.62f, 0.66f); ctx.scale(0.08f, 0.18f, 0.08f); ctx.draw(cyl, Material.CAST_IRON); ctx.pop()
        ctx.push(); ctx.translate(-0.22f, 0.72f, 0.66f); ctx.scale(0.18f, 0.07f, 0.18f); ctx.draw(cyl, Material.CAST_IRON); ctx.pop()
        ctx.pop()

        // =====================================================================
        // 3. PUNJABI HEAVY CHROME FRONT BULL-BAR BUMPER & WEIGHTS
        // =====================================================================
        ctx.push()
        ctx.translate(0f, 0.68f, 1.84f)
        // Lower cast iron front weight stack
        for (wIdx in -3..3) {
            ctx.push(); ctx.translate(wIdx * 0.105f, -0.05f, -0.10f); ctx.scale(0.085f, 0.36f, 0.24f); ctx.draw(box, Material.NH_BLUE_DARK); ctx.pop()
        }
        // Main heavy chrome horizontal bumper bars
        ctx.push(); ctx.translate(0f, -0.04f, 0.12f); ctx.scale(1.16f, 0.18f, 0.12f); ctx.draw(box, Material.CHROME); ctx.pop()
        ctx.push(); ctx.translate(0f, 0.22f, 0.11f); ctx.scale(1.06f, 0.055f, 0.055f); ctx.draw(box, Material.CHROME); ctx.pop()
        ctx.push(); ctx.translate(0f, 0.44f, 0.09f); ctx.scale(0.96f, 0.055f, 0.055f); ctx.draw(box, Material.CHROME); ctx.pop()
        ctx.push(); ctx.translate(0f, 0.64f, 0.06f); ctx.scale(0.84f, 0.05f, 0.05f); ctx.draw(box, Material.CHROME); ctx.pop()
        // Vertical bull-bar uprights
        for (side in listOf(-1f, 1f)) {
            ctx.push(); ctx.translate(side * 0.44f, 0.28f, 0.08f); ctx.scale(0.06f, 0.72f, 0.06f); ctx.draw(box, Material.CHROME); ctx.pop()
            ctx.push(); ctx.translate(side * 0.22f, 0.28f, 0.10f); ctx.scale(0.045f, 0.70f, 0.045f); ctx.draw(box, Material.CHROME); ctx.pop()
            // Red/Gold Punjabi reflectors on bumper corners
            ctx.push(); ctx.translate(side * 0.50f, -0.04f, 0.18f); ctx.scale(0.09f, 0.08f, 0.02f); ctx.draw(box, Material.TAILLIGHT_ON); ctx.pop()
        }
        // Central steel tow hook
        ctx.push(); ctx.translate(0f, -0.10f, 0.20f); ctx.scale(0.08f, 0.08f, 0.14f); ctx.draw(box, Material.STEEL); ctx.pop()
        ctx.pop()

        // =====================================================================
        // 4. TALL CHROME VERTICAL EXHAUST STACK WITH FLAPPER CAP
        // =====================================================================
        ctx.push()
        ctx.translate(0.45f, 1.18f, 0.88f)
        // Curved manifold elbow into stack
        ctx.push(); ctx.translate(-0.08f, 0f, 0f); ctx.rotateZ(90f); ctx.scale(0.11f, 0.18f, 0.11f); ctx.draw(cyl, Material.CHROME); ctx.pop()
        // Heat-shield perforated lower muffler section
        ctx.push(); ctx.translate(0f, 0.42f, 0f); ctx.scale(0.145f, 0.74f, 0.145f); ctx.draw(cyl, Material.CHROME); ctx.pop()
        // Tall polished chrome exhaust pipe
        ctx.push(); ctx.translate(0f, 1.18f, 0f); ctx.scale(0.088f, 0.92f, 0.088f); ctx.draw(cyl, Material.CHROME); ctx.pop()
        // Subtle top angled bevel bend
        ctx.push(); ctx.translate(0.03f, 1.66f, 0f); ctx.rotateZ(-24f); ctx.scale(0.085f, 0.18f, 0.085f); ctx.draw(cyl, Material.CHROME); ctx.pop()
        // Hinged rain flapper cap opens with throttle/RPM!
        val flapAngle = 12f + (throttle * 65f) + (engineRpmNorm * 14f)
        ctx.push(); ctx.translate(0.01f, 1.74f, 0f); ctx.rotateZ(flapAngle); ctx.translate(0.04f, 0f, 0f); ctx.scale(0.11f, 0.015f, 0.11f); ctx.draw(cyl, Material.CHROME); ctx.pop()
        ctx.pop()

        // =====================================================================
        // 5. REAR CURVED FENDERS, TAILLIGHTS & BLINKING INDICATORS
        // =====================================================================
        val leftBlink = blinkOn && (signalState == SignalState.LEFT || signalState == SignalState.HAZARD)
        val rightBlink = blinkOn && (signalState == SignalState.RIGHT || signalState == SignalState.HAZARD)
        val tailMat = if (brake > 0.1f || headlightsOn) Material.TAILLIGHT_ON else Material.TAILLIGHT_OFF

        for (side in listOf(-1f, 1f)) {
            ctx.push()
            ctx.translate(side * 0.92f, 0.82f, -0.92f)
            ctx.draw(fenderMesh, Material.NH_BLUE)
            // Gold fender edge accent strip
            ctx.push(); ctx.translate(side * 0.19f, 0.91f, -0.10f); ctx.scale(0.03f, 0.03f, 0.65f); ctx.draw(box, Material.NH_GOLD); ctx.pop()
            // Top fender passenger seat pad (classic Punjab style!)
            ctx.push(); ctx.translate(0f, 0.96f, -0.05f); ctx.scale(0.32f, 0.09f, 0.56f); ctx.draw(box, Material.LEATHER_SEAT); ctx.pop()
            // Rear chrome grab rail
            ctx.push(); ctx.translate(side * 0.16f, 1.07f, -0.05f); ctx.scale(0.03f, 0.03f, 0.50f); ctx.draw(box, Material.CHROME); ctx.pop()
            // Indicator & taillight housing on rear fender edge
            val blinkMat = if ((side > 0 && rightBlink) || (side < 0 && leftBlink)) Material.BLINKER_ON else Material.BLINKER_OFF
            // Rear tail/brake lamp
            ctx.push(); ctx.translate(0f, 0.68f, -0.68f); ctx.scale(0.14f, 0.08f, 0.05f); ctx.draw(box, tailMat); ctx.pop()
            // Rear amber indicator lamp
            ctx.push(); ctx.translate(side * 0.14f, 0.68f, -0.68f); ctx.scale(0.10f, 0.08f, 0.05f); ctx.draw(box, blinkMat); ctx.pop()
            // Front-facing indicator lamp mounted on fender nose
            ctx.push(); ctx.translate(0f, 0.72f, 0.65f); ctx.scale(0.11f, 0.07f, 0.05f); ctx.draw(box, blinkMat); ctx.pop()
            ctx.pop()
        }

        // =====================================================================
        // 6. COCKPIT: DASHBOARD, ROTATING POWER STEERING, SEAT, SIDE GEARS & MIRRORS
        // =====================================================================
        // Instrument dashboard cowl
        ctx.push(); ctx.translate(0f, 1.38f, -0.18f); ctx.rotateX(-18f); ctx.scale(0.68f, 0.34f, 0.34f); ctx.draw(box, Material.NH_BLUE_DARK); ctx.pop()
        // Instrument gauge panel face
        ctx.push(); ctx.translate(0f, 1.44f, -0.34f); ctx.rotateX(-32f); ctx.scale(0.46f, 0.18f, 0.03f); ctx.draw(box, Material.GRILLE_BLACK); ctx.pop()
        // Gauge glow rings
        for (gx in listOf(-0.12f, 0f, 0.12f)) {
            ctx.push(); ctx.translate(gx, 1.45f, -0.355f); ctx.rotateX(58f); ctx.scale(0.08f, 0.02f, 0.08f); ctx.draw(cyl, Material.LED_BLUE_ON); ctx.pop()
        }

        // Steering column + rotating Power Steering Wheel
        ctx.push()
        ctx.translate(0f, 1.54f, -0.34f)
        ctx.rotateX(-52f)
        ctx.push(); ctx.translate(0f, -0.14f, 0f); ctx.scale(0.075f, 0.34f, 0.075f); ctx.draw(cyl, Material.CAST_IRON); ctx.pop()
        // Wheel rotates smoothly with steering input!
        ctx.rotateY(-steerAngleDeg * 2.2f)
        ctx.draw(steeringRim, Material.GRILLE_BLACK)
        // Center NH blue boss cap + 3 chrome spokes
        ctx.push(); ctx.scale(0.11f, 0.05f, 0.11f); ctx.draw(cyl, Material.NH_BLUE); ctx.pop()
        for (sp in 0 until 3) {
            ctx.push(); ctx.rotateY(sp * 120f); ctx.translate(0.11f, 0f, 0f); ctx.scale(0.22f, 0.025f, 0.038f); ctx.draw(box, Material.CHROME); ctx.pop()
        }
        // Classic Punjabi chrome steering spinner knob!
        ctx.push(); ctx.translate(0.21f, 0.04f, 0f); ctx.scale(0.045f, 0.06f, 0.045f); ctx.draw(cyl, Material.NH_GOLD); ctx.pop()
        ctx.pop()

        // Suspension leather driver seat
        ctx.push()
        ctx.translate(0f, 1.18f, -0.88f)
        ctx.push(); ctx.translate(0f, -0.16f, 0.02f); ctx.scale(0.24f, 0.22f, 0.26f); ctx.draw(box, Material.CAST_IRON); ctx.pop()
        ctx.push(); ctx.scale(0.50f, 0.12f, 0.48f); ctx.draw(box, Material.LEATHER_SEAT); ctx.pop()
        ctx.push(); ctx.translate(0f, 0.28f, -0.20f); ctx.rotateX(-12f); ctx.scale(0.46f, 0.48f, 0.11f); ctx.draw(box, Material.LEATHER_SEAT); ctx.pop()
        // Armrests
        for (side in listOf(-1f, 1f)) {
            ctx.push(); ctx.translate(side * 0.28f, 0.16f, -0.02f); ctx.scale(0.07f, 0.05f, 0.34f); ctx.draw(box, Material.LEATHER_SEAT); ctx.pop()
        }
        ctx.pop()

        // SIDE GEAR SYSTEM (Right-side H-pattern gear lever + Range Hi/Lo lever)
        val (gearTiltX, gearTiltZ) = when (gear) {
            Gear.REVERSE -> Pair(-16f, 12f)
            Gear.NEUTRAL -> Pair(0f, 0f)
            Gear.FIRST -> Pair(16f, -12f)
            Gear.SECOND -> Pair(-16f, -12f)
            Gear.THIRD -> Pair(16f, 0f)
            Gear.FOURTH -> Pair(-16f, 0f)
        }
        ctx.push()
        ctx.translate(0.46f, 0.94f, -0.58f)
        // Side gear console housing
        ctx.push(); ctx.scale(0.18f, 0.26f, 0.36f); ctx.draw(box, Material.NH_BLUE_DARK); ctx.pop()
        // Main gear lever stalk + yellow knob
        ctx.push()
        ctx.translate(0f, 0.12f, 0.05f)
        ctx.rotateX(gearTiltX)
        ctx.rotateZ(gearTiltZ)
        ctx.push(); ctx.translate(0f, 0.20f, 0f); ctx.scale(0.028f, 0.42f, 0.028f); ctx.draw(cyl, Material.CHROME); ctx.pop()
        ctx.push(); ctx.translate(0f, 0.42f, 0f); ctx.scale(0.048f, 0.048f, 0.048f); ctx.draw(sphere, Material.NH_GOLD); ctx.pop()
        ctx.pop()
        // Range Hi/Lo lever stalk + red knob
        val rangeTilt = if (range == RangeMode.HIGH) 18f else -18f
        ctx.push()
        ctx.translate(-0.04f, 0.10f, -0.10f)
        ctx.rotateX(rangeTilt)
        ctx.push(); ctx.translate(0f, 0.18f, 0f); ctx.scale(0.025f, 0.36f, 0.025f); ctx.draw(cyl, Material.CHROME); ctx.pop()
        ctx.push(); ctx.translate(0f, 0.36f, 0f); ctx.scale(0.042f, 0.042f, 0.042f); ctx.draw(sphere, Material.TAILLIGHT_ON); ctx.pop()
        ctx.pop()
        ctx.pop()

        // Dual Chrome Rear-View Side Mirrors with reflective glass
        for (side in listOf(-1f, 1f)) {
            ctx.push()
            ctx.translate(side * 0.72f, 1.84f, -0.05f)
            // Stalk from cowl/canopy pillar
            ctx.push(); ctx.translate(-side * 0.10f, -0.08f, 0f); ctx.rotateZ(side * 55f); ctx.scale(0.025f, 0.28f, 0.025f); ctx.draw(cyl, Material.CHROME); ctx.pop()
            // Housing
            ctx.push(); ctx.scale(0.16f, 0.26f, 0.04f); ctx.draw(box, Material.CHROME); ctx.pop()
            // Reflective PBR glass facing back toward driver
            ctx.push(); ctx.translate(0f, 0f, -0.022f); ctx.scale(0.13f, 0.22f, 0.01f); ctx.draw(box, Material.MIRROR_GLASS); ctx.pop()
            ctx.pop()
        }

        // =====================================================================
        // 7. PUNJABI UMBRELLA CANOPY (CHHATRI) + REAR SOUND SYSTEM (SPEAKERS)
        // =====================================================================
        ctx.push()
        // 4 tall chrome canopy pillars from rear fenders
        for (side in listOf(-1f, 1f)) {
            ctx.push(); ctx.translate(side * 0.86f, 2.02f, -0.58f); ctx.scale(0.048f, 0.88f, 0.048f); ctx.draw(cyl, Material.CHROME); ctx.pop()
            ctx.push(); ctx.translate(side * 0.86f, 2.02f, -1.26f); ctx.scale(0.048f, 0.88f, 0.048f); ctx.draw(cyl, Material.CHROME); ctx.pop()
            // Crossbar rails
            ctx.push(); ctx.translate(side * 0.86f, 2.44f, -0.92f); ctx.scale(0.042f, 0.042f, 0.72f); ctx.draw(box, Material.CHROME); ctx.pop()
        }
        // Horizontal canopy cross support
        ctx.push(); ctx.translate(0f, 2.44f, -0.92f); ctx.scale(1.76f, 0.045f, 0.045f); ctx.draw(box, Material.CHROME); ctx.pop()

        // Slight umbrella sway under RPM & vibration
        ctx.push()
        ctx.translate(0f, 2.46f, -0.92f)
        ctx.rotateZ(sin(timeSec * 4.5f) * (0.4f + engineRpmNorm * 0.6f))
        ctx.draw(canopyMesh, canopyMat)
        // Brass top finial ornament on top of Chhatri!
        ctx.push(); ctx.translate(0f, 0.50f, 0f); ctx.scale(0.06f, 0.18f, 0.06f); ctx.draw(cyl, Material.NH_GOLD); ctx.pop()
        ctx.push(); ctx.translate(0f, 0.60f, 0f); ctx.scale(0.07f, 0.07f, 0.07f); ctx.draw(sphere, Material.NH_GOLD); ctx.pop()
        // Hanging red/gold scalloped decorative tassels around canopy rim
        for (t in 0 until 12) {
            val a = (t * 30.0) * Math.PI / 180.0
            val tx = (kotlin.math.cos(a) * 1.12).toFloat()
            val tz = (kotlin.math.sin(a) * 1.12).toFloat()
            ctx.push()
            ctx.translate(tx, -0.10f, tz)
            ctx.rotateZ(sin(timeSec * 5f + t) * 6f)
            ctx.scale(0.032f, 0.14f, 0.032f)
            ctx.draw(cyl, if (t % 2 == 0) Material.TASSEL_RED else Material.NH_GOLD)
            ctx.pop()
        }
        ctx.pop()

        // PUNJABI SOUND SYSTEM (Dual Woofer / Speaker Deck Box on Canopy Frame)
        ctx.push()
        ctx.translate(0f, 2.18f, -1.26f)
        // Glossy blue/chrome speaker cabinet
        ctx.push(); ctx.scale(1.52f, 0.44f, 0.34f); ctx.draw(box, Material.NH_BLUE_DARK); ctx.pop()
        ctx.push(); ctx.translate(0f, 0.22f, 0f); ctx.scale(1.55f, 0.03f, 0.36f); ctx.draw(box, Material.CHROME); ctx.pop()
        val ledMat = if (musicOn) Material.LED_BLUE_ON else Material.LED_BLUE_OFF
        val coneScale = 1f + bassPulse * 0.10f
        for (sx in listOf(-0.44f, 0.44f)) {
            // Front-facing speaker cone & LED ring
            ctx.push()
            ctx.translate(sx, 0f, 0.18f)
            ctx.rotateX(90f)
            ctx.push(); ctx.scale(0.16f * coneScale, 0.03f, 0.16f * coneScale); ctx.draw(cyl, Material.SPEAKER_CONE); ctx.pop()
            ctx.push(); ctx.scale(0.05f, 0.05f, 0.05f); ctx.draw(cyl, Material.CHROME); ctx.pop()
            ctx.draw(speakerRing, ledMat)
            ctx.pop()
            // Rear-facing bass woofer so you see it from outside chase cam!
            ctx.push()
            ctx.translate(sx, 0f, -0.18f)
            ctx.rotateX(-90f)
            ctx.push(); ctx.scale(0.18f * coneScale, 0.03f, 0.18f * coneScale); ctx.draw(cyl, Material.SPEAKER_CONE); ctx.pop()
            ctx.push(); ctx.scale(0.06f, 0.05f, 0.06f); ctx.draw(cyl, Material.CHROME); ctx.pop()
            ctx.draw(speakerRing, ledMat)
            ctx.pop()
        }
        // Rotating orange beacon on top corner of speaker bar
        ctx.push(); ctx.translate(0f, 0.28f, -0.10f); ctx.scale(0.09f, 0.12f, 0.09f); ctx.draw(cyl, if (signalState == SignalState.HAZARD && blinkOn) Material.BLINKER_ON else Material.BLINKER_OFF); ctx.pop()
        ctx.pop()
        ctx.pop()

        // =====================================================================
        // 8. REAR 3-POINT HYDRAULIC HITCH & SPINNING PTO SHAFT
        // =====================================================================
        ctx.push()
        ctx.translate(0f, 0.62f, -1.26f)
        // PTO stub shaft with yellow guard
        ctx.push()
        ctx.translate(0f, 0.05f, -0.16f)
        ctx.rotateX(90f)
        ctx.rotateY(ptoAngleDeg)
        ctx.scale(0.08f, 0.30f, 0.08f)
        ctx.draw(cyl, Material.IMPLEMENT_YELLOW)
        ctx.pop()
        // Lower lift arms animate vertically with hitchLift (0 = lowered, 1 = raised)
        val armAngle = -14f + hitchLift * 30f
        for (side in listOf(-1f, 1f)) {
            ctx.push()
            ctx.translate(side * 0.44f, -0.05f, -0.08f)
            ctx.rotateX(armAngle)
            ctx.translate(0f, 0f, -0.44f)
            ctx.scale(0.065f, 0.085f, 0.92f)
            ctx.draw(box, Material.CAST_IRON)
            ctx.pop()
        }
        // Top link cylinder
        ctx.push()
        ctx.translate(0f, 0.36f + hitchLift * 0.12f, -0.42f)
        ctx.rotateX(90f - hitchLift * 14f)
        ctx.scale(0.055f, 0.80f, 0.055f)
        ctx.draw(cyl, Material.STEEL)
        ctx.pop()
        ctx.pop()

        ctx.pop() // end chassis shake

        // =====================================================================
        // 9. LARGE V-LUGGED REAR TYRES & STEERABLE FRONT TYRES (Grounded at y=0)
        // =====================================================================
        // Large rear tyres (outerRadius = 0.82)
        for (side in listOf(-1f, 1f)) {
            ctx.push()
            ctx.translate(side * 0.94f, 0.82f, -0.92f)
            ctx.rotateX(rearWheelAngleDeg)
            ctx.draw(rearTyreMesh, Material.RUBBER_TYRE)
            // Classic white/silver deep-dish New Holland wheel rim + blue hub & lugs
            ctx.push(); ctx.rotateZ(90f); ctx.scale(0.92f, 0.34f, 0.92f); ctx.draw(cyl, Material.RIM_WHITE); ctx.pop()
            ctx.push(); ctx.translate(side * 0.14f, 0f, 0f); ctx.rotateZ(90f); ctx.scale(0.46f, 0.14f, 0.46f); ctx.draw(cyl, Material.NH_BLUE); ctx.pop()
            ctx.push(); ctx.translate(side * 0.19f, 0f, 0f); ctx.rotateZ(90f); ctx.scale(0.22f, 0.10f, 0.22f); ctx.draw(cyl, Material.CHROME); ctx.pop()
            // Rim wheel weight ring
            for (b in 0 until 6) {
                val ba = b * 60f
                ctx.push(); ctx.rotateX(ba); ctx.translate(side * 0.19f, 0.30f, 0f); ctx.rotateZ(90f); ctx.scale(0.045f, 0.06f, 0.045f); ctx.draw(cyl, Material.CHROME); ctx.pop()
            }
            ctx.pop()
        }

        // Steerable front tyres (outerRadius = 0.48)
        for (side in listOf(-1f, 1f)) {
            ctx.push()
            ctx.translate(side * 0.82f, 0.48f, 1.38f)
            // Power steering yaw around Y
            ctx.rotateY(steerAngleDeg)
            // Front mudflap small guard
            ctx.push(); ctx.translate(0f, 0.50f, -0.02f); ctx.scale(0.28f, 0.03f, 0.58f); ctx.draw(box, Material.NH_BLUE); ctx.pop()
            // Rolling spin
            ctx.rotateX(frontWheelAngleDeg)
            ctx.draw(frontTyreMesh, Material.RUBBER_TYRE)
            ctx.push(); ctx.rotateZ(90f); ctx.scale(0.56f, 0.24f, 0.56f); ctx.draw(cyl, Material.RIM_WHITE); ctx.pop()
            ctx.push(); ctx.translate(side * 0.10f, 0f, 0f); ctx.rotateZ(90f); ctx.scale(0.26f, 0.10f, 0.26f); ctx.draw(cyl, Material.NH_BLUE); ctx.pop()
            ctx.push(); ctx.translate(side * 0.13f, 0f, 0f); ctx.rotateZ(90f); ctx.scale(0.14f, 0.08f, 0.14f); ctx.draw(cyl, Material.CHROME); ctx.pop()
            ctx.pop()
        }
    }
}
