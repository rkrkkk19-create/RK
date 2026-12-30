package com.example.game.sim

import com.example.game.gl.ParticleSystem
import com.example.game.gl.ProceduralTextures
import com.example.game.model.ControlInput
import com.example.game.model.EquipmentInstance
import com.example.game.model.EquipmentType
import com.example.game.model.Gear
import com.example.game.model.RangeMode
import com.example.game.model.SignalState
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.tan

/**
 * Offline realistic physics & farm simulation engine for NEW HOLLAND 007.
 * Handles:
 *  - Ackerman steering & wheelbase turning kinematics
 *  - Side gear H-pattern ratios (R, N, 1, 2, 3, 4) x Range (L/H)
 *  - Clutch slip, diesel RPM torque curve, engine braking & draft load
 *  - Articulated trailer hitch physics for Tractor Trolley & Water Tanker
 *  - Live soil displacement stamping & particle emission
 *  - Hitch / Unhitch / Bring Nearby for all 6 implements
 */
class TractorPhysics {

    companion object {
        const val FIELD_HALF_SIZE = 28f
        const val WORLD_BOUND = 46f
        const val WHEELBASE = 2.30f
        const val TRACTOR_HITCH_Z = -1.68f
        const val HITCH_SNAP_DIST = 4.9f
    }

    // Tractor spatial state (0 yaw points along +Z, tractor spawns facing the field from staging edge!)
    var x = 0f
    var z = 21.5f
    var yaw = PI.toFloat() // facing -Z right into the expansive golden field!
    var speedMs = 0f
    var steerAngleRad = 0f
    var rpm = 760f
    var engineLoad = 0f
    var fuelPercent = 96f

    var rearWheelAngleDeg = 0f
    var frontWheelAngleDeg = 0f
    var ptoAngleDeg = 0f
    var hitchLift = 1f // 1 = raised, 0 = lowered into soil

    // Driver controls / vehicle states
    var gear = Gear.NEUTRAL
    var range = RangeMode.HIGH
    var headlightsOn = false
    var signalState = SignalState.OFF
    var musicOn = false
    var signalBlinkTimer = 0f
    var signalBlinkOn = false

    // Status toast notification
    var statusMessage: String? = null
    var statusMessageId = 0L
    private var statusTimer = 0f

    // Particle emit accumulators
    private var smokeTimer = 0f
    private var dustTimer = 0f
    private var workStampTimer = 0f
    private var sprayParticleTimer = 0f

    // All 6 Indian farming implements neatly staged beside the farmyard track!
    val equipment: MutableList<EquipmentInstance> = mutableListOf(
        EquipmentInstance(EquipmentType.SMALL_ROTAVATOR, x = -11.0f, z = 25.0f, yaw = PI.toFloat()),
        EquipmentInstance(EquipmentType.LARGE_ROTAVATOR, x = -5.5f, z = 25.5f, yaw = PI.toFloat()),
        EquipmentInstance(EquipmentType.CULTIVATOR, x = 5.5f, z = 25.5f, yaw = PI.toFloat()),
        EquipmentInstance(EquipmentType.PLOUGH, x = 11.0f, z = 25.0f, yaw = PI.toFloat()),
        EquipmentInstance(EquipmentType.TRACTOR_TROLLEY, x = -16.5f, z = 31.0f, yaw = PI.toFloat() * 0.5f),
        EquipmentInstance(EquipmentType.WATER_TANKER, x = 15.5f, z = 31.0f, yaw = -PI.toFloat() * 0.5f),
    )

    var hitchedEquipment: EquipmentInstance? = null
        private set
    var nearbyEquipment: EquipmentInstance? = null
        private set

    // Callback hooks for sound triggers
    var onShiftClick: (() -> Unit)? = null
    var onHydraulicSound: (() -> Unit)? = null

    fun setStatus(msg: String) {
        statusMessage = msg
        statusMessageId++
        statusTimer = 2.6f
    }

    fun shiftGear(newGear: Gear, clutchHeld: Float) {
        if (newGear == gear) return
        gear = newGear
        onShiftClick?.invoke()
        val msg = when {
            newGear == Gear.NEUTRAL -> "Gear: Neutral"
            clutchHeld > 0.25f -> "Gear: ${newGear.label} (${range.label})"
            else -> "Shifted to ${newGear.label} (${range.label})"
        }
        setStatus(msg)
    }

    fun toggleRange() {
        range = if (range == RangeMode.HIGH) RangeMode.LOW else RangeMode.HIGH
        onShiftClick?.invoke()
        setStatus("Range: ${if (range == RangeMode.HIGH) "HIGH" else "LOW"}")
    }

    fun toggleHitch() {
        val current = hitchedEquipment
        if (current != null) {
            current.isHitched = false
            current.isLowered = false
            current.ptoActive = false
            current.sprayActive = false
            current.liftHeight = 0f
            hitchedEquipment = null
            onHydraulicSound?.invoke()
            setStatus("Unhitched ${current.type.displayName}")
            return
        }
        val target = nearbyEquipment ?: return
        target.isHitched = true
        target.isLowered = false
        target.ptoActive = false
        target.sprayActive = false
        hitchedEquipment = target
        hitchLift = 1f
        onHydraulicSound?.invoke()
        setStatus("Hitched ${target.type.displayName}")
    }

    fun toggleLowerRaise() {
        val eq = hitchedEquipment ?: return
        if (eq.type.isTrailer) return
        eq.isLowered = !eq.isLowered
        if (eq.isLowered && eq.type.hasPto) {
            eq.ptoActive = true
        }
        onHydraulicSound?.invoke()
        setStatus(if (eq.isLowered) "${eq.type.shortName} Lowered" else "${eq.type.shortName} Raised")
    }

    fun togglePto() {
        val eq = hitchedEquipment ?: return
        if (!eq.type.hasPto) return
        eq.ptoActive = !eq.ptoActive
        onHydraulicSound?.invoke()
        setStatus(if (eq.ptoActive) "PTO Engaged" else "PTO Disengaged")
    }

    fun toggleTip() {
        val eq = hitchedEquipment ?: return
        if (!eq.type.hasTipper) return
        eq.tipTarget = if (eq.tipTarget > 5f) 0f else 42f
        onHydraulicSound?.invoke()
        setStatus(if (eq.tipTarget > 5f) "Tipping Bed UP" else "Lowering Bed")
    }

    fun toggleSpray() {
        val eq = hitchedEquipment ?: return
        if (!eq.type.hasWaterSpray) return
        eq.sprayActive = !eq.sprayActive
        onHydraulicSound?.invoke()
        setStatus(if (eq.sprayActive) "Water Spray ON" else "Water Spray OFF")
    }

    /** Places and immediately attaches any requested equipment right behind the tractor */
    fun bringAndAttach(type: EquipmentType) {
        val eq = equipment.firstOrNull { it.type == type } ?: return
        hitchedEquipment?.let { prev ->
            prev.isHitched = false
            prev.isLowered = false
            prev.ptoActive = false
            prev.sprayActive = false
            prev.liftHeight = 0f
            // Park previous neatly beside staging zone
            val idx = equipment.indexOf(prev)
            prev.x = -12f + idx * 4.8f
            prev.z = 26f
            prev.yaw = PI.toFloat()
        }
        eq.isHitched = true
        eq.isLowered = false
        eq.ptoActive = false
        eq.sprayActive = false
        eq.tipAngle = 0f
        eq.tipTarget = 0f
        eq.yaw = yaw
        val hitchX = x + sin(yaw) * TRACTOR_HITCH_Z
        val hitchZ = z + cos(yaw) * TRACTOR_HITCH_Z
        eq.x = hitchX + sin(yaw) * (eq.type.hitchOffsetZ - TRACTOR_HITCH_Z)
        eq.z = hitchZ + cos(yaw) * (eq.type.hitchOffsetZ - TRACTOR_HITCH_Z)
        hitchedEquipment = eq
        hitchLift = 1f
        onHydraulicSound?.invoke()
        setStatus("Attached ${eq.type.displayName}")
    }

    fun resetTractorPosition() {
        x = 0f
        z = 21.5f
        yaw = PI.toFloat()
        speedMs = 0f
        gear = Gear.NEUTRAL
        hitchedEquipment?.let { eq ->
            eq.yaw = yaw
            eq.x = x + sin(yaw) * eq.type.hitchOffsetZ
            eq.z = z + cos(yaw) * eq.type.hitchOffsetZ
        }
        setStatus("Returned to Field Entry")
    }

    fun update(
        dt: Float,
        input: ControlInput,
        textures: ProceduralTextures,
        particles: ParticleSystem,
    ) {
        val safeDt = dt.coerceIn(0.001f, 0.05f)

        // Status timer
        if (statusTimer > 0f) {
            statusTimer -= safeDt
            if (statusTimer <= 0f) statusMessage = null
        }

        // Indicator blinking
        if (signalState != SignalState.OFF) {
            signalBlinkTimer += safeDt
            if (signalBlinkTimer >= 0.44f) {
                signalBlinkTimer = 0f
                signalBlinkOn = !signalBlinkOn
            }
        } else {
            signalBlinkTimer = 0f
            signalBlinkOn = false
        }

        // Smooth power steering response
        val targetSteer = (-input.steering * 32f * PI / 180.0).toFloat()
        steerAngleRad += (targetSteer - steerAngleRad) * (safeDt * 6.5f).coerceAtMost(1f)

        // Calculate active implement draft load
        val activeEq = hitchedEquipment
        val isWorkingSoil = activeEq != null && activeEq.isLowered && !activeEq.type.isTrailer && abs(speedMs) > 0.25f
        val baseLoad = when {
            activeEq == null -> 0f
            activeEq.isLowered && !activeEq.type.isTrailer -> activeEq.type.draftLoad * (0.6f + 0.4f * (abs(speedMs) / 4f).coerceAtMost(1f))
            activeEq.type.isTrailer -> activeEq.type.draftLoad * 0.45f * (abs(speedMs) / 6f).coerceAtMost(1f)
            else -> 0.06f
        }
        val targetLoad = (baseLoad + input.throttle * 0.35f).coerceIn(0f, 1f)
        engineLoad += (targetLoad - engineLoad) * (safeDt * 5f).coerceAtMost(1f)

        // Drive physics: Gear ratio * Range * Clutch engagement
        val clutchEngage = (1f - input.clutch).coerceIn(0f, 1f)
        val effectiveGear = gear.ratio != 0f && clutchEngage > 0.05f
        val maxGearSpeedMs = (gear.maxSpeedKmh * range.multiplier) / 3.6f

        if (effectiveGear) {
            val dir = if (gear == Gear.REVERSE) -1f else 1f
            val targetRpm = if (input.throttle > 0.02f) {
                800f + input.throttle * (1850f - engineLoad * 320f)
            } else {
                // Idle crawl torque in low gears
                760f + abs(speedMs) * 140f
            }
            rpm += (targetRpm - rpm) * (safeDt * 4.5f).coerceAtMost(1f)

            val desiredSpeed = dir * (0.14f + input.throttle * 0.86f) * maxGearSpeedMs * clutchEngage
            val accelRate = if (input.throttle > 0.05f) {
                (2.8f + (1f / (abs(gear.ratio) + 0.3f)) * 2.1f) * (1f - engineLoad * 0.42f) * clutchEngage
            } else {
                1.4f // engine braking
            }
            if (input.throttle > 0.05f || abs(speedMs) < maxGearSpeedMs * 0.2f) {
                speedMs += (desiredSpeed - speedMs) * (safeDt * accelRate * 0.55f).coerceAtMost(1f)
            } else {
                speedMs *= (1f - safeDt * 1.4f).coerceAtLeast(0f)
            }
        } else {
            // Neutral or clutch held: engine revs freely!
            val freeRevRpm = 750f + input.throttle * 1950f
            rpm += (freeRevRpm - rpm) * (safeDt * 6.0f).coerceAtMost(1f)
            // Natural rolling drag (higher in tilled soil)
            val rollDrag = if (abs(x) < FIELD_HALF_SIZE && abs(z) < FIELD_HALF_SIZE) 1.35f else 0.72f
            speedMs *= (1f - safeDt * rollDrag).coerceAtLeast(0f)
        }

        // Progressive foot brake
        if (input.brake > 0.02f) {
            val brakeDecel = 7.2f * input.brake * safeDt
            speedMs = when {
                speedMs > brakeDecel -> speedMs - brakeDecel
                speedMs < -brakeDecel -> speedMs + brakeDecel
                else -> 0f
            }
        }

        // Ackerman bicycle model steering kinematics
        if (abs(speedMs) > 0.01f) {
            val angularVel = (speedMs / WHEELBASE) * tan(steerAngleRad)
            yaw += angularVel * safeDt
            x += sin(yaw) * speedMs * safeDt
            z += cos(yaw) * speedMs * safeDt

            // Keep tractor cleanly inside scenic farm bounds
            if (x < -WORLD_BOUND) { x = -WORLD_BOUND; speedMs *= 0.2f }
            if (x > WORLD_BOUND) { x = WORLD_BOUND; speedMs *= 0.2f }
            if (z < -WORLD_BOUND) { z = -WORLD_BOUND; speedMs *= 0.2f }
            if (z > WORLD_BOUND - 6f) { z = WORLD_BOUND - 6f; speedMs *= 0.2f }

            // Spin lugged tyres accurately from circumference!
            rearWheelAngleDeg += Math.toDegrees((speedMs * safeDt / 0.82f).toDouble()).toFloat()
            frontWheelAngleDeg += Math.toDegrees((speedMs * safeDt / 0.48f).toDouble()).toFloat()
        }

        // Smooth fuel burn based on RPM and load
        val burnRate = 0.012f * (rpm / 1000f) * (1f + engineLoad * 1.4f)
        fuelPercent = (fuelPercent - burnRate * safeDt).coerceAtLeast(5f)

        // Smooth 3-point hydraulic hitch lift animation
        val targetLift = if (activeEq != null && activeEq.isLowered && !activeEq.type.isTrailer) 0f else 1f
        hitchLift += (targetLift - hitchLift) * (safeDt * 4.2f).coerceAtMost(1f)

        // Update PTO shaft spin
        val ptoSpinning = activeEq != null && activeEq.ptoActive && activeEq.type.hasPto
        if (ptoSpinning) {
            ptoAngleDeg += (rpm * 0.45f) * safeDt
        }

        // Update hitched equipment transform (rigid 3-point vs articulated trailer!)
        val hitchWorldX = x + sin(yaw) * TRACTOR_HITCH_Z
        val hitchWorldZ = z + cos(yaw) * TRACTOR_HITCH_Z

        if (activeEq != null) {
            if (activeEq.type.isTrailer) {
                // Realistic articulated drawbar hitching physics!
                val drawbarLen = abs(activeEq.type.hitchOffsetZ - TRACTOR_HITCH_Z)
                val dx = hitchWorldX - activeEq.x
                val dz = hitchWorldZ - activeEq.z
                var trailerYaw = atan2(dx, dz)
                // Clamp max jack-knife angle to ±68 degrees so reversing feels smooth & controllable
                val diff = wrapAngle(trailerYaw - yaw)
                val clampedDiff = diff.coerceIn(-1.18f, 1.18f)
                trailerYaw = yaw + clampedDiff
                activeEq.yaw = trailerYaw
                activeEq.x = hitchWorldX - sin(trailerYaw) * drawbarLen
                activeEq.z = hitchWorldZ - cos(trailerYaw) * drawbarLen
                activeEq.wheelAngle += Math.toDegrees((speedMs * safeDt / 0.52f).toDouble()).toFloat()
                activeEq.liftHeight = 0f
                // Animate hydraulic tipping bed angle
                activeEq.tipAngle += (activeEq.tipTarget - activeEq.tipAngle) * (safeDt * 2.4f).coerceAtMost(1f)
            } else {
                // Rigid 3-point hitch implement follows tractor yaw smoothly
                activeEq.yaw = yaw
                activeEq.x = x + sin(yaw) * activeEq.type.hitchOffsetZ
                activeEq.z = z + cos(yaw) * activeEq.type.hitchOffsetZ
                activeEq.liftHeight = hitchLift * 0.34f
                if (activeEq.ptoActive) {
                    activeEq.rotorAngle += (rpm * 0.85f) * safeDt
                }
            }
        }

        // Find nearest unhitched equipment for pulsing 3D hitch marker
        nearbyEquipment = if (activeEq != null) {
            null
        } else {
            equipment
                .filter { !it.isHitched }
                .minByOrNull { hypot(it.x - hitchWorldX, it.z - hitchWorldZ) }
                ?.takeIf { hypot(it.x - hitchWorldX, it.z - hitchWorldZ) < HITCH_SNAP_DIST }
        }

        // Stamp real dynamic displacement furrows & wetness into GPU soil texture!
        if (activeEq != null) {
            workStampTimer += safeDt
            if (workStampTimer >= 0.045f) {
                workStampTimer = 0f
                when {
                    activeEq.type == EquipmentType.SMALL_ROTAVATOR && activeEq.isLowered && activeEq.ptoActive && abs(speedMs) > 0.15f ->
                        textures.stampFieldWork(activeEq.x, activeEq.z, activeEq.yaw, activeEq.type.workWidth, FIELD_HALF_SIZE, ProceduralTextures.WorkMode.ROTAVATOR)
                    activeEq.type == EquipmentType.LARGE_ROTAVATOR && activeEq.isLowered && activeEq.ptoActive && abs(speedMs) > 0.15f ->
                        textures.stampFieldWork(activeEq.x, activeEq.z, activeEq.yaw, activeEq.type.workWidth, FIELD_HALF_SIZE, ProceduralTextures.WorkMode.ROTAVATOR)
                    activeEq.type == EquipmentType.CULTIVATOR && activeEq.isLowered && abs(speedMs) > 0.15f ->
                        textures.stampFieldWork(activeEq.x, activeEq.z, activeEq.yaw, activeEq.type.workWidth, FIELD_HALF_SIZE, ProceduralTextures.WorkMode.CULTIVATOR)
                    activeEq.type == EquipmentType.PLOUGH && activeEq.isLowered && abs(speedMs) > 0.15f ->
                        textures.stampFieldWork(activeEq.x, activeEq.z, activeEq.yaw, activeEq.type.workWidth, FIELD_HALF_SIZE, ProceduralTextures.WorkMode.PLOUGH)
                    activeEq.type == EquipmentType.WATER_TANKER && activeEq.sprayActive -> {
                        val backX = -sin(activeEq.yaw)
                        val backZ = -cos(activeEq.yaw)
                        textures.stampFieldWork(activeEq.x + backX * 2.2f, activeEq.z + backZ * 2.2f, activeEq.yaw, activeEq.type.workWidth, FIELD_HALF_SIZE, ProceduralTextures.WorkMode.WATER)
                    }
                }
            }
        }

        // Emit diesel exhaust smoke puffs from chrome stack top
        val smokeInterval = (0.14f - (rpm / 2700f) * 0.095f).coerceAtLeast(0.032f)
        smokeTimer += safeDt
        if (smokeTimer >= smokeInterval) {
            smokeTimer = 0f
            val fwdX = sin(yaw); val fwdZ = cos(yaw)
            val rightX = cos(yaw); val rightZ = -sin(yaw)
            val stackX = x + rightX * 0.48f + fwdX * 0.88f
            val stackZ = z + rightZ * 0.48f + fwdZ * 0.88f
            particles.emitExhaust(stackX, 2.94f, stackZ, engineLoad.coerceAtLeast(input.throttle * 0.65f), 0.35f)
        }

        // Emit dust clouds from rear tyres & active soil tillage equipment!
        dustTimer += safeDt
        if (dustTimer >= 0.055f && (abs(speedMs) > 0.6f || isWorkingSoil)) {
            dustTimer = 0f
            if (isWorkingSoil && activeEq != null) {
                repeat(2) {
                    val spread = (Math.random().toFloat() - 0.5f) * activeEq.type.workWidth * 0.9f
                    val rx = cos(activeEq.yaw)
                    val rz = -sin(activeEq.yaw)
                    particles.emitSoilDust(
                        activeEq.x + rx * spread,
                        0.28f,
                        activeEq.z + rz * spread,
                        dark = activeEq.type == EquipmentType.PLOUGH,
                    )
                }
            } else if (abs(speedMs) > 1.8f) {
                val side = if (Math.random() > 0.5) 0.94f else -0.94f
                val rx = cos(yaw); val rz = -sin(yaw)
                val fx = sin(yaw); val fz = cos(yaw)
                particles.emitSoilDust(x + rx * side - fx * 0.92f, 0.16f, z + rz * side - fz * 0.92f, dark = false)
            }
        }

        // Emit fan-shaped water tanker spray mist
        if (activeEq != null && activeEq.type == EquipmentType.WATER_TANKER && activeEq.sprayActive) {
            sprayParticleTimer += safeDt
            if (sprayParticleTimer >= 0.028f) {
                sprayParticleTimer = 0f
                val backX = -sin(activeEq.yaw)
                val backZ = -cos(activeEq.yaw)
                val rightX = cos(activeEq.yaw)
                val rightZ = -sin(activeEq.yaw)
                repeat(2) {
                    particles.emitWaterSpray(
                        x = activeEq.x + backX * 1.92f,
                        y = 0.54f,
                        z = activeEq.z + backZ * 1.92f,
                        backX = backX, backZ = backZ,
                        rightX = rightX, rightZ = rightZ,
                    )
                }
            }
        }
    }

    private fun wrapAngle(angle: Float): Float {
        var a = angle
        while (a > PI) a -= (2.0 * PI).toFloat()
        while (a < -PI) a += (2.0 * PI).toFloat()
        return a
    }
}
