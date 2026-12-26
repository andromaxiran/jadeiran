package com.example.ui.screens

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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CameraMode
import com.example.data.CarCatalog
import com.example.data.GameMode
import com.example.data.IranEnvironment
import com.example.data.formatNumberFa
import com.example.data.local.PlayerProfileEntity
import com.example.engine.GameSimulation
import com.example.engine.RenderSceneMode
import com.example.ui.AppScreen
import com.example.ui.components.CoinBadge
import com.example.ui.components.GameGLView
import com.example.ui.components.IranianLicensePlate
import com.example.ui.theme.AsphaltDeep
import com.example.ui.theme.AsphaltStroke
import com.example.ui.theme.Firoozeh
import com.example.ui.theme.GlassCard
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun HomeScreen(
    simulation: GameSimulation,
    profile: PlayerProfileEntity,
    showroomCarKey: String,
    onPlay: () -> Unit,
    onNavigate: (AppScreen) -> Unit,
    onToggleSound: () -> Unit,
    onOpenStore: () -> Unit,
) {
    val car = CarCatalog.carById(profile.selectedCarId)
    val env = IranEnvironment.fromId(profile.selectedEnvId)
    val mode = GameMode.fromId(profile.selectedModeId)

    Box(modifier = Modifier.fillMaxSize().background(AsphaltDeep)) {
        // Full-bleed live interactive 3D showroom background!
        GameGLView(
            simulation = simulation,
            sceneMode = RenderSceneMode.SHOWROOM,
            showroomCarKey = showroomCarKey,
            showroomEnv = env,
            cameraMode = CameraMode.CHASE,
            interactiveRotate = true,
            modifier = Modifier.fillMaxSize(),
        )

        // Subtle atmospheric top/bottom scrims for crisp readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to AsphaltDeep.copy(alpha = 0.78f),
                        0.28f to Color.Transparent,
                        0.62f to Color.Transparent,
                        1.0f to AsphaltDeep.copy(alpha = 0.94f),
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top bar: title + coins + sound toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "جاده ایران",
                        style = MaterialTheme.typography.displayMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = "${env.nameFa} • ${mode.nameFa}",
                        style = MaterialTheme.typography.labelMedium,
                        color = SaffronGold,
                    )
                    Text(
                        text = "سازنده: احمد شمسایی",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CoinBadge(coins = profile.coins, onClick = onOpenStore)
                    Surface(
                        shape = CircleShape,
                        color = GlassCard,
                        border = BorderStroke(1.dp, AsphaltStroke),
                    ) {
                        IconButton(
                            onClick = onToggleSound,
                            modifier = Modifier.testTag("home_sound_button"),
                        ) {
                            Icon(
                                imageVector = if (profile.soundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                                contentDescription = "صدا",
                                tint = if (profile.soundEnabled) Firoozeh else TextSecondary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }

            // Bottom showcase panel & primary CTA
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 540.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Active car strip with authentic Iranian plate
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = GlassCard,
                    border = BorderStroke(1.dp, AsphaltStroke),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = car.nameFa,
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary,
                            )
                            Text(
                                text = "بهترین رکورد: ${formatNumberFa(profile.bestScore)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary,
                            )
                        }
                        IranianLicensePlate(car = car)
                    }
                }

                // Primary Start Race CTA
                Button(
                    onClick = onPlay,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .testTag("start_game_button"),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Firoozeh,
                        contentColor = AsphaltDeep,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(30.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "شروع رانندگی",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }

                // Quick navigation row (48dp+ touch targets)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    QuickMenuButton(
                        label = "گاراژ",
                        icon = Icons.Rounded.DirectionsCar,
                        accent = SaffronGold,
                        onClick = { onNavigate(AppScreen.GARAGE) },
                        modifier = Modifier.weight(1f).testTag("nav_garage_button"),
                    )
                    QuickMenuButton(
                        label = "مسیرها",
                        icon = Icons.Rounded.Map,
                        accent = Firoozeh,
                        onClick = { onNavigate(AppScreen.TRACKS) },
                        modifier = Modifier.weight(1f).testTag("nav_tracks_button"),
                    )
                    QuickMenuButton(
                        label = "رکوردها",
                        icon = Icons.Rounded.EmojiEvents,
                        accent = SaffronGold,
                        onClick = { onNavigate(AppScreen.RECORDS) },
                        modifier = Modifier.weight(1f).testTag("nav_records_button"),
                    )
                    QuickMenuButton(
                        label = "تنظیمات",
                        icon = Icons.Rounded.Settings,
                        accent = TextSecondary,
                        onClick = { onNavigate(AppScreen.SETTINGS) },
                        modifier = Modifier.weight(1f).testTag("nav_settings_button"),
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickMenuButton(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(64.dp),
        shape = RoundedCornerShape(16.dp),
        color = GlassCard,
        border = BorderStroke(1.dp, AsphaltStroke),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary,
                maxLines = 1,
            )
        }
    }
}
