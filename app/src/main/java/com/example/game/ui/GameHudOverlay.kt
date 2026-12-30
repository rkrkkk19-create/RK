package com.example.game.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Agriculture
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Highlight
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.model.ControlInput
import com.example.game.model.Gear
import com.example.game.model.HudSnapshot
import com.example.game.model.RangeMode
import com.example.game.model.SignalState
import com.example.game.model.SteeringMode
import com.example.ui.theme.ChromeSilver
import com.example.ui.theme.CockpitCarbon
import com.example.ui.theme.CockpitOutline
import com.example.ui.theme.CockpitSurface
import com.example.ui.theme.DieselRed
import com.example.ui.theme.FieldEmerald
import com.example.ui.theme.HarvestAmber
import com.example.ui.theme.HarvestGold
import com.example.ui.theme.NewHollandBlue
import com.example.ui.theme.NewHollandBlueBright
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.roundToInt

@Composable
fun GameHudOverlay(
    hud: HudSnapshot,
    controlInput: ControlInput,
    onCycleCamera: () -> Unit,
    onToggleLights: () -> Unit,
    onSignalChange: (SignalState) -> Unit,
    onToggleMusic: () -> Unit,
    onToggleHitch: () -> Unit,
    onToggleLowerRaise: () -> Unit,
    onTogglePto: () -> Unit,
    onToggleTip: () -> Unit,
    onToggleSpray: () -> Unit,
    onShiftGear: (Gear) -> Unit,
    onToggleRange: () -> Unit,
    onOpenEquipment: () -> Unit,
    onPause: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        // =====================================================================
        // TOP BAR: Telemetry Gauge + Camera + Lights + Signals + Horn + Pause
        // =====================================================================
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            // Left: Speed / RPM / Gear / Field % cluster
            TelemetryCluster(hud = hud)

            // Center: Floating Status Toast when hitching / shifting / changing cam
            AnimatedVisibility(
                visible = hud.statusMessage != null,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                Surface(
                    color = CockpitCarbon.copy(alpha = 0.82f),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, HarvestGold.copy(alpha = 0.7f)),
                    modifier = Modifier.padding(top = 4.dp),
                ) {
                    Text(
                        text = hud.statusMessage.orEmpty(),
                        style = MaterialTheme.typography.labelLarge,
                        color = HarvestGold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    )
                }
            }

            // Right: Utility Icon Bar (all ≥48.dp touch target!)
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Camera mode switcher pill
                Surface(
                    onClick = onCycleCamera,
                    color = CockpitSurface.copy(alpha = 0.82f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, NewHollandBlueBright.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("camera_cycle_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Videocam,
                            contentDescription = stringResource(R.string.desc_camera),
                            tint = HarvestGold,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = hud.cameraMode.label.uppercase(),
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
                        )
                    }
                }

                HudIconToggle(
                    icon = Icons.Rounded.Highlight,
                    contentDesc = stringResource(R.string.desc_headlights),
                    active = hud.headlightsOn,
                    activeColor = HarvestGold,
                    onClick = onToggleLights,
                    tag = "headlights_button",
                )
                HudIconToggle(
                    icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDesc = stringResource(R.string.desc_left_indicator),
                    active = hud.signalState == SignalState.LEFT || (hud.signalState == SignalState.HAZARD && hud.signalBlinkOn),
                    activeColor = if (hud.signalBlinkOn) HarvestAmber else FieldEmerald,
                    onClick = {
                        onSignalChange(if (hud.signalState == SignalState.LEFT) SignalState.OFF else SignalState.LEFT)
                    },
                    tag = "signal_left_button",
                )
                HudIconToggle(
                    icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDesc = stringResource(R.string.desc_right_indicator),
                    active = hud.signalState == SignalState.RIGHT || (hud.signalState == SignalState.HAZARD && hud.signalBlinkOn),
                    activeColor = if (hud.signalBlinkOn) HarvestAmber else FieldEmerald,
                    onClick = {
                        onSignalChange(if (hud.signalState == SignalState.RIGHT) SignalState.OFF else SignalState.RIGHT)
                    },
                    tag = "signal_right_button",
                )
                HudIconToggle(
                    icon = Icons.Rounded.Warning,
                    contentDesc = stringResource(R.string.desc_hazard),
                    active = hud.signalState == SignalState.HAZARD,
                    activeColor = if (hud.signalBlinkOn) DieselRed else HarvestAmber,
                    onClick = {
                        onSignalChange(if (hud.signalState == SignalState.HAZARD) SignalState.OFF else SignalState.HAZARD)
                    },
                    tag = "hazard_button",
                )
                HudIconToggle(
                    icon = Icons.Rounded.GraphicEq,
                    contentDesc = stringResource(R.string.desc_music),
                    active = hud.musicOn,
                    activeColor = NewHollandBlueBright,
                    onClick = onToggleMusic,
                    tag = "music_button",
                )
                HudIconToggle(
                    icon = Icons.Rounded.Agriculture,
                    contentDesc = stringResource(R.string.desc_equipment_panel),
                    active = hud.hitchedEquipment != null,
                    activeColor = HarvestGold,
                    onClick = onOpenEquipment,
                    tag = "equipment_button",
                )
                HudIconToggle(
                    icon = Icons.Rounded.Pause,
                    contentDesc = stringResource(R.string.desc_pause),
                    active = false,
                    activeColor = TextPrimary,
                    onClick = onPause,
                    tag = "pause_button",
                )
            }
        }

        // =====================================================================
        // BOTTOM LEFT: Implement Actions + Power Steering Wheel / Arrows
        // =====================================================================
        Column(
            modifier = Modifier.align(Alignment.BottomStart),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.Start,
        ) {
            // Contextual Hitch / Raise / Lower / PTO / Tip / Spray bar
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (hud.hitchedEquipment != null) {
                    val eq = hud.hitchedEquipment
                    ActionChip(
                        label = stringResource(R.string.btn_unhitch),
                        icon = Icons.Rounded.LinkOff,
                        accent = DieselRed,
                        onClick = onToggleHitch,
                        tag = "unhitch_button",
                    )
                    if (!eq.isTrailer) {
                        ActionChip(
                            label = if (hud.equipmentLowered) stringResource(R.string.btn_raise_tool) else stringResource(R.string.btn_lower_tool),
                            icon = if (hud.equipmentLowered) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                            accent = if (hud.equipmentLowered) FieldEmerald else HarvestGold,
                            onClick = onToggleLowerRaise,
                            tag = "lift_button",
                        )
                    }
                    if (eq.hasPto) {
                        ActionChip(
                            label = stringResource(R.string.btn_pto),
                            icon = Icons.Rounded.RotateRight,
                            accent = if (hud.ptoActive) FieldEmerald else ChromeSilver,
                            onClick = onTogglePto,
                            tag = "pto_button",
                        )
                    }
                    if (eq.hasTipper) {
                        ActionChip(
                            label = stringResource(R.string.btn_tip),
                            icon = if (hud.tipTargetUp) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                            accent = if (hud.tipTargetUp) HarvestGold else ChromeSilver,
                            onClick = onToggleTip,
                            tag = "tip_button",
                        )
                    }
                    if (eq.hasWaterSpray) {
                        ActionChip(
                            label = stringResource(R.string.btn_spray),
                            icon = Icons.Rounded.WaterDrop,
                            accent = if (hud.sprayActive) NewHollandBlueBright else ChromeSilver,
                            onClick = onToggleSpray,
                            tag = "spray_button",
                        )
                    }
                } else if (hud.nearbyEquipment != null) {
                    ActionChip(
                        label = "${stringResource(R.string.btn_hitch)} ${hud.nearbyEquipment.shortName}",
                        icon = Icons.Rounded.Link,
                        accent = HarvestGold,
                        onClick = onToggleHitch,
                        tag = "hitch_button",
                    )
                }

                // Air Horn hold button
                HoldActionChip(
                    label = stringResource(R.string.btn_horn),
                    icon = Icons.Rounded.Campaign,
                    accent = HarvestGold,
                    onPressedChange = { controlInput.hornPressed = it },
                    tag = "horn_button",
                )
            }

            // Steering Control (Interactive Power Steering Wheel OR Arrows)
            if (hud.steeringMode == SteeringMode.WHEEL) {
                InteractiveSteeringWheel(
                    steerAngleDeg = hud.steeringAngleDeg,
                    onSteerChange = { controlInput.steering = it },
                )
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SteerArrowButton(
                        icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        desc = "Steer Left",
                        onHold = { held -> controlInput.steering = if (held) -1f else if (controlInput.steering < 0f) 0f else controlInput.steering },
                    )
                    SteerArrowButton(
                        icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        desc = "Steer Right",
                        onHold = { held -> controlInput.steering = if (held) 1f else if (controlInput.steering > 0f) 0f else controlInput.steering },
                    )
                }
            }
        }

        // =====================================================================
        // BOTTOM RIGHT: Side Gear H-Shifter + Multi-Touch Pedals (Clutch / Brake / Accel)
        // =====================================================================
        Row(
            modifier = Modifier.align(Alignment.BottomEnd),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Side Gear System (R, N, 1, 2, 3, 4 + L/H Range)
            SideGearShifter(
                currentGear = hud.gear,
                currentRange = hud.range,
                onShift = onShiftGear,
                onToggleRange = onToggleRange,
            )

            // Multi-touch pedals
            PedalControl(
                label = "CLU",
                accent = ChromeSilver,
                heightDp = 96,
                widthDp = 50,
                onValueChange = { controlInput.clutch = it },
                tag = "clutch_pedal",
            )
            PedalControl(
                label = "BRK",
                accent = DieselRed,
                heightDp = 104,
                widthDp = 54,
                onValueChange = { controlInput.brake = it },
                tag = "brake_pedal",
            )
            PedalControl(
                label = "GAS",
                accent = FieldEmerald,
                heightDp = 126,
                widthDp = 58,
                onValueChange = { controlInput.throttle = it },
                tag = "accelerator_pedal",
            )
        }
    }
}

@Composable
private fun TelemetryCluster(hud: HudSnapshot) {
    Surface(
        color = CockpitSurface.copy(alpha = 0.84f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, CockpitOutline),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Compact RPM Arc Gauge
            Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                val rpmNorm = ((hud.rpm - 700f) / 2000f).coerceIn(0f, 1f)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawArc(
                        color = Color(0xFF2B3A50),
                        startAngle = 135f,
                        sweepAngle = 270f,
                        useCenter = false,
                        style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round),
                        size = Size(size.width, size.height),
                    )
                    drawArc(
                        color = if (rpmNorm > 0.82f) DieselRed else HarvestGold,
                        startAngle = 135f,
                        sweepAngle = 270f * rpmNorm,
                        useCenter = false,
                        style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round),
                        size = Size(size.width, size.height),
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = hud.speedKmh.roundToInt().toString(),
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp),
                        color = TextPrimary,
                    )
                    Text(
                        text = "KM/H",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp),
                        color = TextSecondary,
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${hud.rpm.roundToInt()} RPM",
                        style = MaterialTheme.typography.labelLarge,
                        color = HarvestGold,
                    )
                    Surface(
                        color = NewHollandBlue,
                        shape = RoundedCornerShape(4.dp),
                    ) {
                        Text(
                            text = "${hud.gear.label}·${hud.range.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "FIELD ${hud.fieldCoveragePercent.roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = FieldEmerald,
                    )
                    Text(
                        text = "FUEL ${hud.fuelPercent.roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = ChromeSilver,
                    )
                }
                if (hud.hitchedEquipment != null) {
                    Text(
                        text = hud.hitchedEquipment.displayName.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = NewHollandBlueBright,
                    )
                }
            }
        }
    }
}

@Composable
private fun HudIconToggle(
    icon: ImageVector,
    contentDesc: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    tag: String,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (active) activeColor.copy(alpha = 0.24f) else CockpitSurface.copy(alpha = 0.80f),
        border = BorderStroke(1.dp, if (active) activeColor else CockpitOutline),
        modifier = Modifier
            .size(48.dp)
            .testTag(tag),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDesc,
                tint = if (active) activeColor else ChromeSilver,
                modifier = Modifier.size(21.dp),
            )
        }
    }
}

@Composable
private fun ActionChip(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    tag: String,
) {
    Surface(
        onClick = onClick,
        color = CockpitCarbon.copy(alpha = 0.84f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.2.dp, accent),
        modifier = Modifier
            .height(48.dp)
            .testTag(tag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Text(text = label, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
        }
    }
}

@Composable
private fun HoldActionChip(
    label: String,
    icon: ImageVector,
    accent: Color,
    onPressedChange: (Boolean) -> Unit,
    tag: String,
) {
    var pressed by remember { mutableStateOf(false) }
    Surface(
        color = if (pressed) accent.copy(alpha = 0.35f) else CockpitCarbon.copy(alpha = 0.84f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.2.dp, accent),
        modifier = Modifier
            .height(48.dp)
            .testTag(tag)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        onPressedChange(true)
                        tryAwaitRelease()
                        pressed = false
                        onPressedChange(false)
                    },
                )
            },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(imageVector = icon, contentDescription = stringResource(R.string.desc_horn), tint = accent, modifier = Modifier.size(18.dp))
            Text(text = label, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
        }
    }
}

@Composable
private fun InteractiveSteeringWheel(
    steerAngleDeg: Float,
    onSteerChange: (Float) -> Unit,
) {
    val wheelDesc = stringResource(R.string.desc_steering_wheel)
    var localWheelDeg by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .size(134.dp)
            .clip(CircleShape)
            .background(CockpitCarbon.copy(alpha = 0.42f))
            .semantics { contentDescription = wheelDesc }
            .testTag("power_steering_wheel")
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { },
                    onDragEnd = {
                        localWheelDeg = 0f
                        onSteerChange(0f)
                    },
                    onDragCancel = {
                        localWheelDeg = 0f
                        onSteerChange(0f)
                    },
                    onDrag = { change, _ ->
                        val center = Offset(size.width * 0.5f, size.height * 0.5f)
                        val prev = change.previousPosition - center
                        val curr = change.position - center
                        val prevA = atan2(prev.y, prev.x)
                        val currA = atan2(curr.y, curr.x)
                        var delta = currA - prevA
                        while (delta > PI) delta -= (2.0 * PI).toFloat()
                        while (delta < -PI) delta += (2.0 * PI).toFloat()
                        localWheelDeg = (localWheelDeg + Math.toDegrees(delta.toDouble()).toFloat()).coerceIn(-120f, 120f)
                        onSteerChange((localWheelDeg / 90f).coerceIn(-1f, 1f))
                        change.consume()
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        val displayAngle = if (localWheelDeg != 0f) localWheelDeg else -steerAngleDeg * 2.4f
        Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
            val r = size.minDimension * 0.5f
            val c = Offset(size.width * 0.5f, size.height * 0.5f)
            rotate(degrees = displayAngle, pivot = c) {
                // Outer leather rim
                drawCircle(
                    color = Color(0xFF101824),
                    radius = r - 6.dp.toPx(),
                    center = c,
                    style = Stroke(width = 14.dp.toPx()),
                )
                drawCircle(
                    color = Color(0xFF42546C),
                    radius = r - 6.dp.toPx(),
                    center = c,
                    style = Stroke(width = 2.dp.toPx()),
                )
                // Gold top-center marker
                drawLine(
                    color = HarvestGold,
                    start = Offset(c.x, c.y - r + 1.dp.toPx()),
                    end = Offset(c.x, c.y - r + 13.dp.toPx()),
                    strokeWidth = 6.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                // 3 Chrome spokes
                for (angle in listOf(90f, 210f, 330f)) {
                    rotate(degrees = angle, pivot = c) {
                        drawLine(
                            color = ChromeSilver.copy(alpha = 0.85f),
                            start = c,
                            end = Offset(c.x + r - 12.dp.toPx(), c.y),
                            strokeWidth = 8.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                }
                // New Holland royal blue hub boss
                drawCircle(color = NewHollandBlue, radius = 22.dp.toPx(), center = c)
                drawCircle(color = HarvestGold, radius = 22.dp.toPx(), center = c, style = Stroke(width = 2.dp.toPx()))
                // Punjabi spinner knob
                drawCircle(color = HarvestGold, radius = 7.dp.toPx(), center = Offset(c.x + r - 6.dp.toPx(), c.y))
            }
        }
        Text(
            text = "NH",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = TextPrimary,
        )
    }
}

@Composable
private fun SteerArrowButton(
    icon: ImageVector,
    desc: String,
    onHold: (Boolean) -> Unit,
) {
    var held by remember { mutableStateOf(false) }
    Surface(
        color = if (held) NewHollandBlue.copy(alpha = 0.9f) else CockpitSurface.copy(alpha = 0.80f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.5.dp, if (held) HarvestGold else CockpitOutline),
        modifier = Modifier
            .size(64.dp)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        held = true
                        onHold(true)
                        tryAwaitRelease()
                        held = false
                        onHold(false)
                    },
                )
            },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(imageVector = icon, contentDescription = desc, tint = TextPrimary, modifier = Modifier.size(34.dp))
        }
    }
}

@Composable
private fun SideGearShifter(
    currentGear: Gear,
    currentRange: RangeMode,
    onShift: (Gear) -> Unit,
    onToggleRange: () -> Unit,
) {
    Surface(
        color = CockpitSurface.copy(alpha = 0.86f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, CockpitOutline),
    ) {
        Column(
            modifier = Modifier.padding(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // H-pattern row 1: R, 1, 3
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                GearButton(Gear.REVERSE, currentGear == Gear.REVERSE, onShift)
                GearButton(Gear.FIRST, currentGear == Gear.FIRST, onShift)
                GearButton(Gear.THIRD, currentGear == Gear.THIRD, onShift)
            }
            // H-pattern row 2: N, 2, 4
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                GearButton(Gear.NEUTRAL, currentGear == Gear.NEUTRAL, onShift)
                GearButton(Gear.SECOND, currentGear == Gear.SECOND, onShift)
                GearButton(Gear.FOURTH, currentGear == Gear.FOURTH, onShift)
            }
            // Range toggle bar: LOW / HIGH
            Surface(
                onClick = onToggleRange,
                color = if (currentRange == RangeMode.HIGH) NewHollandBlue else HarvestAmber.copy(alpha = 0.85f),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .width(152.dp)
                    .height(48.dp)
                    .testTag("range_toggle_button"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "RANGE: ${if (currentRange == RangeMode.HIGH) "HIGH (H)" else "LOW (L)"}",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (currentRange == RangeMode.HIGH) TextPrimary else CockpitCarbon,
                    )
                }
            }
        }
    }
}

@Composable
private fun GearButton(gear: Gear, selected: Boolean, onShift: (Gear) -> Unit) {
    val bg = when {
        selected && gear == Gear.REVERSE -> DieselRed
        selected -> HarvestGold
        else -> CockpitCarbon.copy(alpha = 0.85f)
    }
    val fg = if (selected && gear != Gear.REVERSE) CockpitCarbon else TextPrimary
    Surface(
        onClick = { onShift(gear) },
        color = bg,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, if (selected) TextPrimary else CockpitOutline),
        modifier = Modifier
            .size(48.dp)
            .testTag("gear_${gear.label.lowercase()}_button"),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(text = gear.label, style = MaterialTheme.typography.titleLarge, color = fg)
        }
    }
}

@Composable
private fun PedalControl(
    label: String,
    accent: Color,
    heightDp: Int,
    widthDp: Int,
    onValueChange: (Float) -> Unit,
    tag: String,
) {
    var pressed by remember { mutableStateOf(false) }
    Surface(
        color = if (pressed) accent.copy(alpha = 0.42f) else CockpitSurface.copy(alpha = 0.86f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.5.dp, if (pressed) accent else CockpitOutline),
        modifier = Modifier
            .width(widthDp.dp)
            .height(heightDp.dp)
            .testTag(tag)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        onValueChange(1f)
                        tryAwaitRelease()
                        pressed = false
                        onValueChange(0f)
                    },
                )
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 8.dp, horizontal = 6.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Rubber grip grooves mimicking real steel tractor pedals
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                repeat(4) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (pressed) accent else ChromeSilver.copy(alpha = 0.35f)),
                    )
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (pressed) TextPrimary else accent,
            )
        }
    }
}
