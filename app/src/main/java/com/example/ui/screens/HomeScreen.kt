package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Speed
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CameraMode
import com.example.data.CarCatalog
import com.example.data.GameMode
import com.example.data.IranEnvironment
import com.example.data.formatDistanceFa
import com.example.data.formatNumberFa
import com.example.data.local.PlayerProfileEntity
import com.example.data.toPersianDigits
import com.example.engine.GameSimulation
import com.example.engine.RenderSceneMode
import com.example.ui.AppScreen
import com.example.ui.components.CoinBadge
import com.example.ui.components.GameGLView
import com.example.ui.components.IranianLicensePlate
import com.example.ui.theme.AsphaltDeep
import com.example.ui.theme.AsphaltElevated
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
        // Live 3D scenic Bam-e Tehran overlook with Milad Tower, golden sunset, parked car & standing driver!
        GameGLView(
            simulation = simulation,
            sceneMode = RenderSceneMode.HOME_SCENIC,
            showroomCarKey = showroomCarKey,
            showroomEnv = IranEnvironment.TEHRAN_HEMMAT,
            cameraMode = CameraMode.CHASE,
            interactiveRotate = false,
            modifier = Modifier.fillMaxSize(),
        )

        // Subtle atmospheric top/bottom scrims keeping the Milad Tower + car + driver completely clear!
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to AsphaltDeep.copy(alpha = 0.72f),
                        0.22f to Color.Transparent,
                        0.66f to Color.Transparent,
                        1.0f to AsphaltDeep.copy(alpha = 0.90f),
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top bar: Brand header + Coins + Sound toggle + Live compact stats strip
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(
                        modifier = Modifier.weight(1f, fill = false).padding(end = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Firoozeh)
                            )
                            Text(
                                text = "جاده ایران",
                                style = MaterialTheme.typography.displayMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = GlassCard,
                            border = BorderStroke(1.dp, SaffronGold.copy(alpha = 0.45f)),
                        ) {
                            Text(
                                text = "${env.nameFa} • ${mode.nameFa}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SaffronGold,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                            )
                        }
                        Text(
                            text = "سازنده: احمد شمسایی",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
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

                // Compact live driver stats strip (real Room DB values)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HomeStatChip(
                        icon = Icons.Rounded.EmojiEvents,
                        label = "رکورد",
                        value = formatNumberFa(profile.bestScore),
                        accent = SaffronGold,
                        modifier = Modifier.weight(1f),
                    )
                    HomeStatChip(
                        icon = Icons.Rounded.Route,
                        label = "مسافت",
                        value = formatDistanceFa(profile.totalDistanceMeters),
                        accent = Firoozeh,
                        modifier = Modifier.weight(1f),
                    )
                    HomeStatChip(
                        icon = Icons.Rounded.Speed,
                        label = "سبقت",
                        value = profile.totalOvertakes.toPersianDigits(),
                        accent = Color(0xFF4CC9F0),
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Bottom showcase panel & primary CTA
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 540.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(bottom = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Active car card with speed bar + authentic Iranian license plate
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = GlassCard,
                    border = BorderStroke(1.dp, Firoozeh.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = car.nameFa,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Text(
                                    text = "حداکثر سرعت: ${car.maxKmh.toPersianDigits()} کیلومتر",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Firoozeh,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            IranianLicensePlate(car = car)
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(AsphaltElevated),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth((car.maxKmh / 280f).coerceIn(0.25f, 1f))
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(Brush.horizontalGradient(listOf(Firoozeh, SaffronGold))),
                            )
                        }
                    }
                }

                // Primary Start Race + Prominent Cafe Bazaar Coin Store CTA (responsive on narrow/low-res screens)
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val stackCtas = maxWidth < 340.dp
                    if (stackCtas) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = onPlay,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("start_game_button"),
                                shape = RoundedCornerShape(16.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Firoozeh,
                                    contentColor = AsphaltDeep,
                                ),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(26.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "شروع رانندگی",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                )
                            }

                            Surface(
                                onClick = onOpenStore,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("home_buy_coins_button"),
                                shape = RoundedCornerShape(16.dp),
                                color = SaffronGold.copy(alpha = 0.18f),
                                border = BorderStroke(1.5.dp, SaffronGold.copy(alpha = 0.85f)),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ShoppingBag,
                                        contentDescription = "خرید سکه",
                                        tint = SaffronGold,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "خرید سکه",
                                        fontSize = 15.sp,
                                        color = SaffronGold,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Button(
                                onClick = onPlay,
                                modifier = Modifier
                                    .weight(1.3f)
                                    .height(56.dp)
                                    .testTag("start_game_button"),
                                shape = RoundedCornerShape(18.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Firoozeh,
                                    contentColor = AsphaltDeep,
                                ),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(24.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "شروع رانندگی",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            Surface(
                                onClick = onOpenStore,
                                modifier = Modifier
                                    .weight(0.95f)
                                    .height(56.dp)
                                    .testTag("home_buy_coins_button"),
                                shape = RoundedCornerShape(18.dp),
                                color = SaffronGold.copy(alpha = 0.18f),
                                border = BorderStroke(1.5.dp, SaffronGold.copy(alpha = 0.85f)),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ShoppingBag,
                                        contentDescription = "خرید سکه",
                                        tint = SaffronGold,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "خرید سکه",
                                        fontSize = 14.sp,
                                        color = SaffronGold,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                // Rich quick navigation row (48dp+ touch targets)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                        accent = Color(0xFF94A3B8),
                        onClick = { onNavigate(AppScreen.SETTINGS) },
                        modifier = Modifier.weight(1f).testTag("nav_settings_button"),
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeStatChip(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = GlassCard,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(15.dp))
            }
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    softWrap = false,
                )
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
        modifier = modifier.height(66.dp),
        shape = RoundedCornerShape(16.dp),
        color = GlassCard,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accent,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}
