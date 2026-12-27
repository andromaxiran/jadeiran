package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CameraMode
import com.example.data.ControlMode
import com.example.data.IranEnvironment
import com.example.data.formatDistanceFa
import com.example.data.formatNumberFa
import com.example.data.local.PlayerProfileEntity
import com.example.data.toPersianDigits
import com.example.engine.GamePhase
import com.example.engine.GameSimulation
import com.example.engine.HudSnapshot
import com.example.engine.RenderSceneMode
import com.example.ui.RaceSummary
import com.example.ui.components.AnalogSpeedometer
import com.example.ui.components.GameGLView
import com.example.ui.theme.AsphaltDeep
import com.example.ui.theme.AsphaltElevated
import com.example.ui.theme.AsphaltStroke
import com.example.ui.theme.BrakeRed
import com.example.ui.theme.Firoozeh
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GlassDark
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@Composable
fun GamePlayScreen(
    simulation: GameSimulation,
    hud: HudSnapshot,
    profile: PlayerProfileEntity,
    cameraMode: CameraMode,
    summary: RaceSummary?,
    onSteer: (Float) -> Unit,
    onThrottle: (Boolean) -> Unit,
    onBrake: (Boolean) -> Unit,
    onNitro: (Boolean) -> Unit,
    onHorn: () -> Unit,
    onCycleCamera: () -> Unit,
    onToggleSound: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onHome: () -> Unit,
    onSyncAudio: () -> Unit,
) {
    val env = IranEnvironment.fromId(profile.selectedEnvId)
    val controlMode = ControlMode.fromId(profile.controlModeId)

    LaunchedEffect(hud.phase, hud.speedKmh, hud.nitroActive) {
        onSyncAudio()
    }

    var leftHeld by remember { mutableStateOf(false) }
    var rightHeld by remember { mutableStateOf(false) }

    LaunchedEffect(leftHeld, rightHeld) {
        val dir = when {
            leftHeld && !rightHeld -> -1f
            rightHeld && !leftHeld -> 1f
            else -> 0f
        }
        onSteer(dir)
    }

    var visiblePopup by remember { mutableStateOf<String?>(null) }
    var visiblePopupPenalty by remember { mutableStateOf(false) }
    LaunchedEffect(hud.popupToken) {
        if (hud.popupText != null) {
            visiblePopup = hud.popupText
            visiblePopupPenalty = hud.popupIsPenalty
            delay(if (hud.popupIsPenalty) 1400 else 1150)
            visiblePopup = null
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(AsphaltDeep)) {
        // Real-time 3D highway
        GameGLView(
            simulation = simulation,
            sceneMode = RenderSceneMode.RACE,
            showroomCarKey = "",
            showroomEnv = env,
            cameraMode = cameraMode,
            interactiveRotate = false,
            modifier = Modifier.fillMaxSize(),
        )

        // Racing HUD (adaptive layout for compact portrait phones vs wide landscape/tablets)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            val isCompact = maxWidth < 520.dp

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // TOP HUD: score, coins (always visible!), timer, speedometer, quick buttons, nitro & slope
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (isCompact) {
                        // Portrait Row 1: Full-width Score + Coins (+ Timer in Time Attack) — zero squeezing!
                        ScoreCoinsCard(
                            hud = hud,
                            modifier = Modifier.fillMaxWidth(),
                            spreadEvenly = true,
                        )
                        // Portrait Row 2: Speedometer on left; Quick Actions + Nitro/Slope cleanly stacked on right
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            AnalogSpeedometer(
                                speedKmh = hud.speedKmh,
                                nitroActive = hud.nitroActive,
                                diameter = 86.dp,
                            )
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    HudIconButton(Icons.Rounded.Videocam, "تغییر دوربین", onCycleCamera, "hud_camera_button")
                                    HudIconButton(Icons.Rounded.Campaign, "بوق", onHorn, "hud_horn_button")
                                    HudIconButton(
                                        if (profile.soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                                        "صدا",
                                        onToggleSound,
                                        "hud_sound_button",
                                    )
                                    HudIconButton(Icons.Rounded.Pause, "توقف بازی", onPause, "hud_pause_button")
                                }
                                NitroGaugeCard(hud = hud, widthDp = 152.dp)
                                SlopeBadge(hud = hud)
                            }
                        }
                    } else {
                        // Landscape / Expanded Row 1: Stats pill + Quick Action buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ScoreCoinsCard(
                                hud = hud,
                                modifier = Modifier.weight(1f, fill = false),
                                spreadEvenly = false,
                            )
                            Spacer(Modifier.width(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                HudIconButton(Icons.Rounded.Videocam, "تغییر دوربین", onCycleCamera, "hud_camera_button")
                                HudIconButton(Icons.Rounded.Campaign, "بوق", onHorn, "hud_horn_button")
                                HudIconButton(
                                    if (profile.soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                                    "صدا",
                                    onToggleSound,
                                    "hud_sound_button",
                                )
                                HudIconButton(Icons.Rounded.Pause, "توقف بازی", onPause, "hud_pause_button")
                            }
                        }

                        // Landscape Row 2: Analog Needle Speedometer & Nitro bar strip
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            AnalogSpeedometer(
                                speedKmh = hud.speedKmh,
                                nitroActive = hud.nitroActive,
                                diameter = 114.dp,
                            )
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                NitroGaugeCard(hud = hud, widthDp = 150.dp)
                                SlopeBadge(hud = hud)
                            }
                        }
                    }
                }

                // Center overtake / combo / wrong-way bonus popups
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (hud.wrongWayBonus && hud.phase == GamePhase.RUNNING) {
                            Surface(
                                shape = CircleShape,
                                color = BrakeRed.copy(alpha = 0.88f),
                            ) {
                                Text(
                                    "لاین مخالف! امتیاز ۱.۸ برابر",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                                )
                            }
                        }
                        AnimatedVisibility(
                            visible = visiblePopup != null,
                            enter = fadeIn() + scaleIn(initialScale = 0.82f),
                            exit = fadeOut(),
                        ) {
                            val accent = if (visiblePopupPenalty) BrakeRed else SaffronGold
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (visiblePopupPenalty) BrakeRed.copy(alpha = 0.90f) else GlassCard,
                                border = BorderStroke(1.5.dp, if (visiblePopupPenalty) Color.White else accent),
                            ) {
                                Text(
                                    text = (visiblePopup ?: "").toPersianDigits(),
                                    color = if (visiblePopupPenalty) Color.White else accent,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                }

                // BOTTOM CONTROLS: LTR physical ergonomics (left thumb = steering, right thumb = pedals)
                if (hud.phase == GamePhase.RUNNING) {
                    androidx.compose.runtime.CompositionLocalProvider(
                        androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            if (controlMode == ControlMode.BUTTONS) {
                                val padW = if (isCompact) 64.dp else 72.dp
                                val padGap = if (isCompact) 8.dp else 12.dp
                                Row(horizontalArrangement = Arrangement.spacedBy(padGap)) {
                                    HoldControlPad(
                                        label = "چپ",
                                        icon = Icons.Rounded.ChevronLeft,
                                        activeColor = Firoozeh,
                                        onPressChange = { leftHeld = it },
                                        modifier = Modifier.size(padW).testTag("steer_left_button"),
                                    )
                                    HoldControlPad(
                                        label = "راست",
                                        icon = Icons.Rounded.ChevronRight,
                                        activeColor = Firoozeh,
                                        onPressChange = { rightHeld = it },
                                        modifier = Modifier.size(padW).testTag("steer_right_button"),
                                    )
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = GlassCard,
                                    border = BorderStroke(1.dp, Firoozeh.copy(alpha = 0.5f)),
                                ) {
                                    Text(
                                        "کنترل با چرخش گوشی",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Firoozeh,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    )
                                }
                            }

                            if (isCompact) {
                                // Portrait ergonomics: Nitro stacked neatly above Brake + Gas so EVERY pedal fits clearly!
                                Column(
                                    horizontalAlignment = Alignment.End,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    HoldControlPad(
                                        label = "نیترو",
                                        icon = Icons.Rounded.Bolt,
                                        activeColor = Firoozeh,
                                        onPressChange = onNitro,
                                        compactRow = true,
                                        modifier = Modifier.width(134.dp).height(48.dp).testTag("nitro_button"),
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.Bottom,
                                    ) {
                                        HoldControlPad(
                                            label = "ترمز",
                                            icon = null,
                                            activeColor = BrakeRed,
                                            onPressChange = onBrake,
                                            modifier = Modifier.width(58.dp).height(68.dp).testTag("brake_button"),
                                        )
                                        HoldControlPad(
                                            label = "گاز",
                                            icon = null,
                                            activeColor = SaffronGold,
                                            onPressChange = onThrottle,
                                            modifier = Modifier.width(68.dp).height(84.dp).testTag("gas_button"),
                                        )
                                    }
                                }
                            } else {
                                // Landscape pedals cluster: Nitro + Brake + Gas side-by-side
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Bottom,
                                ) {
                                    HoldControlPad(
                                        label = "نیترو",
                                        icon = Icons.Rounded.Bolt,
                                        activeColor = Firoozeh,
                                        onPressChange = onNitro,
                                        modifier = Modifier.size(62.dp).testTag("nitro_button"),
                                    )
                                    HoldControlPad(
                                        label = "ترمز",
                                        icon = null,
                                        activeColor = BrakeRed,
                                        onPressChange = onBrake,
                                        modifier = Modifier.width(64.dp).height(72.dp).testTag("brake_button"),
                                    )
                                    HoldControlPad(
                                        label = "گاز",
                                        icon = null,
                                        activeColor = SaffronGold,
                                        onPressChange = onThrottle,
                                        modifier = Modifier.width(72.dp).height(94.dp).testTag("gas_button"),
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Spacer(Modifier.height(10.dp))
                }
            }
        }

        // PAUSE Overlay (responsive for both portrait and short landscape screens)
        if (hud.phase == GamePhase.PAUSED) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(GlassDark)
                    .windowInsetsPadding(WindowInsets.safeDrawing),
                contentAlignment = Alignment.Center,
            ) {
                val isShortLandscape = maxHeight < 460.dp && maxWidth > maxHeight
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = AsphaltElevated,
                    border = BorderStroke(1.dp, AsphaltStroke),
                    modifier = Modifier
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                        .width(if (isShortLandscape) 400.dp else 310.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(if (isShortLandscape) 16.dp else 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(if (isShortLandscape) 10.dp else 12.dp),
                    ) {
                        Text(
                            "توقف بازی",
                            style = if (isShortLandscape) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.headlineMedium,
                            color = TextPrimary,
                        )
                        Button(
                            onClick = onResume,
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("resume_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Firoozeh, contentColor = AsphaltDeep),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null)
                            Spacer(Modifier.width(6.dp))
                            Text("ادامه بازی", fontWeight = FontWeight.Bold)
                        }
                        if (isShortLandscape) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                OutlinedButton(
                                    onClick = onRestart,
                                    modifier = Modifier.weight(1f).height(48.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, AsphaltStroke),
                                ) {
                                    Icon(Icons.Rounded.Refresh, null, tint = SaffronGold, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("شروع مجدد", color = TextPrimary, maxLines = 1, softWrap = false)
                                }
                                OutlinedButton(
                                    onClick = onHome,
                                    modifier = Modifier.weight(1f).height(48.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, AsphaltStroke),
                                ) {
                                    Icon(Icons.Rounded.Home, null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("منوی اصلی", color = TextSecondary, maxLines = 1, softWrap = false)
                                }
                            }
                        } else {
                            OutlinedButton(
                                onClick = onRestart,
                                modifier = Modifier.fillMaxWidth().height(50.dp),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, AsphaltStroke),
                            ) {
                                Icon(Icons.Rounded.Refresh, null, tint = SaffronGold)
                                Spacer(Modifier.width(6.dp))
                                Text("شروع مجدد", color = TextPrimary)
                            }
                            OutlinedButton(
                                onClick = onHome,
                                modifier = Modifier.fillMaxWidth().height(50.dp),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, AsphaltStroke),
                            ) {
                                Icon(Icons.Rounded.Home, null, tint = TextSecondary)
                                Spacer(Modifier.width(6.dp))
                                Text("بازگشت به منو", color = TextSecondary)
                            }
                        }
                    }
                }
            }
        }

        // GAME OVER / TIME UP Summary Overlay (two-column compact card on landscape so buttons are ALWAYS visible!)
        if ((hud.phase == GamePhase.GAME_OVER || hud.phase == GamePhase.TIME_UP) && summary != null) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(GlassDark)
                    .windowInsetsPadding(WindowInsets.safeDrawing),
                contentAlignment = Alignment.Center,
            ) {
                val isShortLandscape = maxHeight < 500.dp && maxWidth > maxHeight
                val statsBox: @Composable (Modifier) -> Unit = { boxMod ->
                    Column(
                        modifier = boxMod
                            .clip(RoundedCornerShape(16.dp))
                            .background(AsphaltDeep.copy(alpha = 0.6f))
                            .padding(if (isShortLandscape) 12.dp else 14.dp),
                        verticalArrangement = Arrangement.spacedBy(if (isShortLandscape) 6.dp else 8.dp),
                    ) {
                        SummaryRow("امتیاز نهایی", formatNumberFa(summary.score), TextPrimary)
                        SummaryRow("سکه دریافتی", "+${formatNumberFa(summary.coinsEarned)}", SaffronGold)
                        SummaryRow("مسافت", formatDistanceFa(summary.distanceMeters), Firoozeh)
                        SummaryRow("سبقت نزدیک", summary.overtakes.toPersianDigits(), Firoozeh)
                        SummaryRow("حداکثر سرعت", "${summary.maxSpeedKmh.toPersianDigits()} کیلومتر", TextPrimary)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = AsphaltElevated,
                    border = BorderStroke(1.5.dp, if (summary.isNewRecord) SaffronGold else AsphaltStroke),
                    modifier = Modifier
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                        .width(if (isShortLandscape) minOf(maxWidth - 40.dp, 580.dp) else 330.dp),
                ) {
                    if (isShortLandscape) {
                        Row(
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            statsBox(Modifier.weight(1.1f))
                            Column(
                                modifier = Modifier.weight(0.95f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = if (summary.isTimeUp) "پایان زمان!" else "تصادف!",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = if (summary.isTimeUp) SaffronGold else BrakeRed,
                                )
                                if (summary.isNewRecord) {
                                    Surface(shape = CircleShape, color = SaffronGold.copy(alpha = 0.2f)) {
                                        Text(
                                            "رکورد جدید!",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = SaffronGold,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                                Spacer(Modifier.height(2.dp))
                                Button(
                                    onClick = onRestart,
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("restart_game_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Firoozeh, contentColor = AsphaltDeep),
                                ) {
                                    Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("مسابقه دوباره", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, maxLines = 1, softWrap = false)
                                }
                                OutlinedButton(
                                    onClick = onHome,
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("gameover_home_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, AsphaltStroke),
                                ) {
                                    Icon(Icons.Rounded.Home, null, tint = TextSecondary, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("منوی اصلی", color = TextPrimary, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = if (summary.isTimeUp) "پایان زمان!" else "تصادف!",
                                style = MaterialTheme.typography.headlineLarge,
                                color = if (summary.isTimeUp) SaffronGold else BrakeRed,
                            )
                            if (summary.isNewRecord) {
                                Surface(shape = CircleShape, color = SaffronGold.copy(alpha = 0.2f)) {
                                    Text(
                                        "رکورد جدید!",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = SaffronGold,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            statsBox(Modifier.fillMaxWidth())
                            Button(
                                onClick = onRestart,
                                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("restart_game_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Firoozeh, contentColor = AsphaltDeep),
                            ) {
                                Icon(Icons.Rounded.Refresh, null)
                                Spacer(Modifier.width(6.dp))
                                Text("مسابقه دوباره", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                            }
                            OutlinedButton(
                                onClick = onHome,
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("gameover_home_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, AsphaltStroke),
                            ) {
                                Icon(Icons.Rounded.Home, null, tint = TextSecondary)
                                Spacer(Modifier.width(6.dp))
                                Text("منوی اصلی", color = TextPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScoreCoinsCard(
    hud: HudSnapshot,
    modifier: Modifier = Modifier,
    spreadEvenly: Boolean,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = GlassCard,
        border = BorderStroke(1.dp, AsphaltStroke),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (spreadEvenly) Arrangement.SpaceEvenly else Arrangement.spacedBy(14.dp),
        ) {
            Column(horizontalAlignment = if (spreadEvenly) Alignment.CenterHorizontally else Alignment.Start) {
                Text("امتیاز", style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1)
                Text(
                    text = formatCompactFa(hud.score),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(26.dp)
                    .background(AsphaltStroke.copy(alpha = 0.7f)),
            )
            Column(horizontalAlignment = if (spreadEvenly) Alignment.CenterHorizontally else Alignment.Start) {
                Text("سکه", style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(Icons.Rounded.MonetizationOn, null, tint = SaffronGold, modifier = Modifier.size(15.dp))
                    Text(
                        text = formatCompactFa(hud.coins),
                        style = MaterialTheme.typography.titleMedium,
                        color = SaffronGold,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
            if (hud.timeLeftSec != null) {
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(26.dp)
                        .background(AsphaltStroke.copy(alpha = 0.7f)),
                )
                Column(horizontalAlignment = if (spreadEvenly) Alignment.CenterHorizontally else Alignment.Start) {
                    Text("زمان", style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1)
                    Text(
                        text = "${hud.timeLeftSec.toPersianDigits()} ث",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (hud.timeLeftSec <= 15) BrakeRed else SaffronGold,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun NitroGaugeCard(hud: HudSnapshot, widthDp: androidx.compose.ui.unit.Dp) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = GlassCard,
        border = BorderStroke(1.dp, AsphaltStroke),
        modifier = Modifier.width(widthDp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(Icons.Rounded.Bolt, null, tint = Firoozeh, modifier = Modifier.size(16.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(AsphaltElevated),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(hud.nitro.coerceIn(0f, 1f))
                        .clip(CircleShape)
                        .background(Brush.horizontalGradient(listOf(Firoozeh, Color(0xFF4CC9F0)))),
                )
            }
        }
    }
}

@Composable
private fun SlopeBadge(hud: HudSnapshot) {
    if (kotlin.math.abs(hud.slopePercent) >= 3 && hud.phase == GamePhase.RUNNING) {
        val uphill = hud.slopePercent > 0
        val slopeTint = if (uphill) SaffronGold else Firoozeh
        Surface(
            shape = CircleShape,
            color = GlassCard,
            border = BorderStroke(1.dp, slopeTint.copy(alpha = 0.7f)),
        ) {
            Text(
                text = if (uphill) {
                    "سربالایی ▲ ${hud.slopePercent.toPersianDigits()}٪"
                } else {
                    "سرپایینی ▼ ${(-hud.slopePercent).toPersianDigits()}٪"
                },
                style = MaterialTheme.typography.labelSmall,
                color = slopeTint,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun HudIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    tag: String,
) {
    Surface(
        shape = CircleShape,
        color = GlassCard,
        border = BorderStroke(1.dp, AsphaltStroke),
    ) {
        IconButton(onClick = onClick, modifier = Modifier.testTag(tag)) {
            Icon(icon, contentDescription = contentDescription, tint = TextPrimary, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun HoldControlPad(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    activeColor: Color,
    onPressChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    compactRow: Boolean = false,
) {
    var pressed by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(18.dp))
            .background(if (pressed) activeColor.copy(alpha = 0.85f) else GlassCard)
            .border(
                width = if (pressed) 2.dp else 1.5.dp,
                color = if (pressed) Color.White else activeColor.copy(alpha = 0.7f),
                shape = RoundedCornerShape(18.dp),
            )
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    onPressChange(true)
                    waitForUpOrCancellation()
                    pressed = false
                    onPressChange(false)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        if (compactRow && icon != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (pressed) AsphaltDeep else activeColor,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (pressed) AsphaltDeep else TextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = if (pressed) AsphaltDeep else activeColor,
                        modifier = Modifier.size(26.dp),
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (pressed) AsphaltDeep else TextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Text(value, style = MaterialTheme.typography.titleMedium, color = valueColor, fontWeight = FontWeight.Bold)
    }
}

private fun formatCompactFa(value: Int): String = when {
    value >= 1_000_000 -> "${String.format("%.1f", value / 1_000_000f)}M".toPersianDigits()
    value >= 100_000 -> "${(value / 1_000).toPersianDigits()}K"
    else -> formatNumberFa(value)
}
