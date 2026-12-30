package com.example.game.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Agriculture
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.model.EquipmentType
import com.example.game.model.GameSettings
import com.example.game.model.GraphicsQuality
import com.example.game.model.LightingPreset
import com.example.game.model.SteeringMode
import com.example.ui.theme.ChromeSilver
import com.example.ui.theme.CockpitCarbon
import com.example.ui.theme.CockpitOutline
import com.example.ui.theme.CockpitSurface
import com.example.ui.theme.CockpitSurfaceElevated
import com.example.ui.theme.DieselRed
import com.example.ui.theme.FieldEmerald
import com.example.ui.theme.HarvestGold
import com.example.ui.theme.NewHollandBlue
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun EquipmentSelectorOverlay(
    hitchedType: EquipmentType?,
    onAttachEquipment: (EquipmentType) -> Unit,
    onUnhitchCurrent: () -> Unit,
    onClose: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CockpitCarbon.copy(alpha = 0.72f))
            .clickable(onClick = onClose)
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            color = CockpitSurface,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.5.dp, NewHollandBlue),
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxWidth()
                .clickable(enabled = false) {},
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Agriculture, contentDescription = null, tint = HarvestGold, modifier = Modifier.size(24.dp))
                        Text(
                            text = "FARMING EQUIPMENT (6)",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary,
                        )
                    }
                    IconButton(onClick = onClose, modifier = Modifier.testTag("close_equipment_button")) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.desc_close), tint = ChromeSilver)
                    }
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    items(EquipmentType.entries) { type ->
                        val isAttached = hitchedType == type
                        Surface(
                            color = if (isAttached) NewHollandBlue.copy(alpha = 0.25f) else CockpitSurfaceElevated,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.2.dp, if (isAttached) HarvestGold else CockpitOutline),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = type.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isAttached) HarvestGold else TextPrimary,
                                )
                                Text(
                                    text = type.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    maxLines = 2,
                                )
                                if (type.workWidth > 0f) {
                                    Text(
                                        text = "Width: ${type.workWidth}m",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = FieldEmerald,
                                    )
                                }
                                Button(
                                    onClick = {
                                        if (isAttached) onUnhitchCurrent() else onAttachEquipment(type)
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isAttached) DieselRed else NewHollandBlue,
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("equip_${type.name.lowercase()}_button"),
                                ) {
                                    Icon(
                                        imageVector = if (isAttached) Icons.Rounded.LinkOff else Icons.Rounded.Link,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (isAttached) stringResource(R.string.btn_unhitch) else stringResource(R.string.btn_hitch),
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsOverlay(
    settings: GameSettings,
    onUpdateSettings: (GameSettings) -> Unit,
    onResetField: () -> Unit,
    onResetTractor: () -> Unit,
    onClose: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CockpitCarbon.copy(alpha = 0.74f))
            .clickable(onClick = onClose)
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            color = CockpitSurface,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.5.dp, NewHollandBlue),
            modifier = Modifier
                .widthIn(max = 580.dp)
                .fillMaxWidth()
                .clickable(enabled = false) {},
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, tint = HarvestGold)
                        Text(text = stringResource(R.string.btn_settings), style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    }
                    IconButton(onClick = onClose, modifier = Modifier.testTag("close_settings_button")) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.desc_close), tint = ChromeSilver)
                    }
                }

                // Graphics Quality selector
                Text(text = stringResource(R.string.label_graphics_quality), style = MaterialTheme.typography.titleMedium, color = ChromeSilver)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    GraphicsQuality.entries.forEach { q ->
                        val active = settings.graphicsQuality == q
                        Surface(
                            onClick = { onUpdateSettings(settings.copy(graphicsQuality = q)) },
                            color = if (active) NewHollandBlue else CockpitSurfaceElevated,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (active) HarvestGold else CockpitOutline),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("quality_${q.name.lowercase()}"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(text = q.label, style = MaterialTheme.typography.labelLarge, color = if (active) HarvestGold else TextPrimary)
                            }
                        }
                    }
                }

                // HDRI Lighting Preset
                Text(text = stringResource(R.string.label_lighting_preset), style = MaterialTheme.typography.titleMedium, color = ChromeSilver)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    LightingPreset.entries.forEach { p ->
                        val active = settings.lightingPreset == p
                        Surface(
                            onClick = { onUpdateSettings(settings.copy(lightingPreset = p)) },
                            color = if (active) NewHollandBlue else CockpitSurfaceElevated,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (active) HarvestGold else CockpitOutline),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("lighting_${p.name.lowercase()}"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(text = p.label.uppercase(), style = MaterialTheme.typography.labelLarge, color = if (active) HarvestGold else TextPrimary)
                            }
                        }
                    }
                }

                // Steering Mode
                Text(text = stringResource(R.string.label_steering_mode), style = MaterialTheme.typography.titleMedium, color = ChromeSilver)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    SteeringMode.entries.forEach { m ->
                        val active = settings.steeringMode == m
                        Surface(
                            onClick = { onUpdateSettings(settings.copy(steeringMode = m)) },
                            color = if (active) NewHollandBlue else CockpitSurfaceElevated,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (active) HarvestGold else CockpitOutline),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(text = m.label.uppercase(), style = MaterialTheme.typography.labelLarge, color = if (active) HarvestGold else TextPrimary)
                            }
                        }
                    }
                }

                // Engine Audio Switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = if (settings.audioEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                            contentDescription = null,
                            tint = HarvestGold,
                        )
                        Text(text = stringResource(R.string.label_sound), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    Switch(
                        checked = settings.audioEnabled,
                        onCheckedChange = { onUpdateSettings(settings.copy(audioEnabled = it)) },
                        colors = SwitchDefaults.colors(checkedThumbColor = HarvestGold, checkedTrackColor = NewHollandBlue),
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { onResetField(); onClose() },
                        border = BorderStroke(1.dp, HarvestGold.copy(alpha = 0.7f)),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp), tint = HarvestGold)
                        Spacer(Modifier.width(6.dp))
                        Text(text = stringResource(R.string.btn_reset_field), style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                    }
                    OutlinedButton(
                        onClick = { onResetTractor(); onClose() },
                        border = BorderStroke(1.dp, ChromeSilver.copy(alpha = 0.5f)),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Text(text = "RESET TRACTOR", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                    }
                }
            }
        }
    }
}

@Composable
fun PauseOverlay(
    onResume: () -> Unit,
    onOpenEquipment: () -> Unit,
    onOpenSettings: () -> Unit,
    onMainMenu: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CockpitCarbon.copy(alpha = 0.76f)),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            color = CockpitSurface,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.5.dp, HarvestGold),
            modifier = Modifier.width(340.dp),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(text = "PAUSED", style = MaterialTheme.typography.headlineMedium, color = HarvestGold)
                Button(
                    onClick = onResume,
                    colors = ButtonDefaults.buttonColors(containerColor = NewHollandBlue),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("resume_button"),
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = HarvestGold)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.btn_resume), style = MaterialTheme.typography.titleLarge)
                }
                OutlinedButton(
                    onClick = onOpenEquipment,
                    border = BorderStroke(1.dp, CockpitOutline),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Icon(Icons.Rounded.Agriculture, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.btn_equipment), style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onOpenSettings,
                    border = BorderStroke(1.dp, CockpitOutline),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.btn_settings), style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onMainMenu,
                    border = BorderStroke(1.dp, DieselRed.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Icon(Icons.Rounded.Home, contentDescription = null, modifier = Modifier.size(18.dp), tint = DieselRed)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.btn_main_menu), style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                }
            }
        }
    }
}
