package com.example.game.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Agriculture
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.CockpitCarbon
import com.example.ui.theme.HarvestGold
import com.example.ui.theme.NewHollandBlue
import com.example.ui.theme.NewHollandBlueDeep
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun MainMenuScreen(
    onDriveNow: () -> Unit,
    onOpenEquipment: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_menu_hero)
    } else {
        null
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Photorealistic full-bleed Punjab golden hour New Holland tractor hero image
        AsyncImage(
            model = R.drawable.img_menu_hero,
            contentDescription = stringResource(R.string.desc_menu_hero),
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Cinematic asymmetrical dark navy vignette so title & CTAs read crisply over golden sky
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0.0f to CockpitCarbon.copy(alpha = 0.88f),
                            0.45f to NewHollandBlueDeep.copy(alpha = 0.52f),
                            1.0f to Color.Transparent,
                        )
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to CockpitCarbon.copy(alpha = 0.45f),
                            0.65f to Color.Transparent,
                            1.0f to CockpitCarbon.copy(alpha = 0.72f),
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 36.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Subtle authenticity badge top-left
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = NewHollandBlue.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, HarvestGold.copy(alpha = 0.8f)),
                ) {
                    Text(
                        text = "PUNJAB EDITION",
                        style = MaterialTheme.typography.labelSmall,
                        color = HarvestGold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                Text(
                    text = "HDRI  •  DISPLACEMENT MAP  •  PBR 3D",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextPrimary.copy(alpha = 0.82f),
                )
            }

            // Hero Title Block
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "NEW HOLLAND",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 52.sp,
                        letterSpacing = 3.sp,
                    ),
                    color = TextPrimary,
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Surface(
                        color = HarvestGold,
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = "007",
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = CockpitCarbon,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp),
                        )
                    }
                    Text(
                        text = stringResource(R.string.menu_subtitle),
                        style = MaterialTheme.typography.titleLarge,
                        color = TextSecondary,
                    )
                }
            }

            // Action Controls Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onDriveNow,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NewHollandBlue,
                        contentColor = TextPrimary,
                    ),
                    border = BorderStroke(1.5.dp, HarvestGold),
                    modifier = Modifier
                        .height(54.dp)
                        .testTag("drive_now_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = HarvestGold,
                        modifier = Modifier.size(26.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.btn_drive_now),
                        style = MaterialTheme.typography.titleLarge,
                    )
                }

                OutlinedButton(
                    onClick = onOpenEquipment,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, TextPrimary.copy(alpha = 0.45f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = CockpitCarbon.copy(alpha = 0.62f),
                        contentColor = TextPrimary,
                    ),
                    modifier = Modifier
                        .height(54.dp)
                        .testTag("menu_equipment_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Agriculture,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.btn_equipment),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                OutlinedButton(
                    onClick = onOpenSettings,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, TextPrimary.copy(alpha = 0.45f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = CockpitCarbon.copy(alpha = 0.62f),
                        contentColor = TextPrimary,
                    ),
                    modifier = Modifier
                        .height(54.dp)
                        .testTag("menu_settings_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.btn_settings),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}
