package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CarCatalog
import com.example.data.ControlMode
import com.example.data.GameMode
import com.example.data.IranEnvironment
import com.example.data.formatDistanceFa
import com.example.data.formatNumberFa
import com.example.data.local.PlayerProfileEntity
import com.example.data.local.RaceRecordEntity
import com.example.data.toPersianDigits
import com.example.ui.theme.AsphaltDeep
import com.example.ui.theme.AsphaltElevated
import com.example.ui.theme.AsphaltStroke
import com.example.ui.theme.Firoozeh
import com.example.ui.theme.GlassCard
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun RecordsScreen(
    profile: PlayerProfileEntity,
    records: List<RaceRecordEntity>,
    onBack: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AsphaltDeep)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.Center),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(shape = CircleShape, color = GlassCard, border = BorderStroke(1.dp, AsphaltStroke)) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("records_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "بازگشت", tint = TextPrimary)
                    }
                }
                Text("رکوردها و آمار", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StatCard("بهترین رکورد", formatNumberFa(profile.bestScore), SaffronGold, Modifier.weight(1f))
                StatCard("کل مسافت", formatDistanceFa(profile.totalDistanceMeters), Firoozeh, Modifier.weight(1f))
                StatCard("سبقت نزدیک", profile.totalOvertakes.toPersianDigits(), TextPrimary, Modifier.weight(1f))
            }

            Spacer(Modifier.height(14.dp))

            if (records.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(Icons.Rounded.EmojiEvents, null, tint = SaffronGold.copy(alpha = 0.45f), modifier = Modifier.size(64.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("هنوز مسابقه‌ای ثبت نشده", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Text(
                        "با پراید یا ماشین دلخواهت وارد جاده شو و اولین رکورد رو ثبت کن!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    itemsIndexed(records, key = { _, r -> r.id }) { idx, rec ->
                        val car = CarCatalog.carById(rec.carId)
                        val env = IranEnvironment.fromId(rec.envId)
                        val mode = GameMode.fromId(rec.modeId)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = AsphaltElevated,
                            border = BorderStroke(1.dp, if (idx == 0) SaffronGold.copy(alpha = 0.6f) else AsphaltStroke),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (idx == 0) SaffronGold else AsphaltDeep,
                                        modifier = Modifier.size(34.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = (idx + 1).toPersianDigits(),
                                                color = if (idx == 0) AsphaltDeep else TextPrimary,
                                                fontWeight = FontWeight.ExtraBold,
                                            )
                                        }
                                    }
                                    Column {
                                        Text(car.nameFa, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                        Text("${env.nameFa} • ${mode.nameFa}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(formatNumberFa(rec.score), style = MaterialTheme.typography.titleMedium, color = SaffronGold, fontWeight = FontWeight.ExtraBold)
                                    Text("${rec.maxSpeedKmh.toPersianDigits()} کیلومتر", style = MaterialTheme.typography.labelSmall, color = Firoozeh)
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
private fun StatCard(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = AsphaltElevated,
        border = BorderStroke(1.dp, AsphaltStroke),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, color = color, fontWeight = FontWeight.ExtraBold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1)
        }
    }
}

@Composable
fun SettingsScreen(
    profile: PlayerProfileEntity,
    onSelectControlMode: (ControlMode) -> Unit,
    onToggleSound: () -> Unit,
    onToggleVibration: () -> Unit,
    onOpenStore: () -> Unit,
    onBack: () -> Unit,
) {
    val activeControl = ControlMode.fromId(profile.controlModeId)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AsphaltDeep)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(shape = CircleShape, color = GlassCard, border = BorderStroke(1.dp, AsphaltStroke)) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "بازگشت", tint = TextPrimary)
                    }
                }
                Text("تنظیمات", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
            }

            Text("روش کنترل خودرو", style = MaterialTheme.typography.titleMedium, color = SaffronGold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ControlMode.entries.forEach { mode ->
                    val selected = mode == activeControl
                    Surface(
                        onClick = { onSelectControlMode(mode) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) Firoozeh.copy(alpha = 0.16f) else AsphaltElevated,
                        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) Firoozeh else AsphaltStroke),
                        modifier = Modifier.weight(1f).testTag("control_mode_${mode.id}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = if (mode == ControlMode.BUTTONS) Icons.Rounded.TouchApp else Icons.Rounded.PhoneAndroid,
                                contentDescription = null,
                                tint = if (selected) Firoozeh else TextSecondary,
                                modifier = Modifier.size(28.dp),
                            )
                            Text(mode.nameFa, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(mode.subtitleFa, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            Text("صدا و بازخورد", style = MaterialTheme.typography.titleMedium, color = SaffronGold)

            SettingSwitchRow(
                title = "صدای موتور و جلوه‌های صوتی",
                subtitle = "صدای واقعی موتور، بوق، سکه و برخورد",
                icon = Icons.Rounded.VolumeUp,
                checked = profile.soundEnabled,
                onToggle = onToggleSound,
            )
            SettingSwitchRow(
                title = "لرزش گوشی (ویبره)",
                subtitle = "لرزش هنگام سبقت نزدیک، سکه و تصادف",
                icon = Icons.Rounded.Vibration,
                checked = profile.vibrationEnabled,
                onToggle = onToggleVibration,
            )

            Spacer(Modifier.height(4.dp))
            Text("فروشگاه", style = MaterialTheme.typography.titleMedium, color = SaffronGold)
            Surface(
                onClick = onOpenStore,
                shape = RoundedCornerShape(16.dp),
                color = SaffronGold.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, SaffronGold.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth().testTag("settings_buy_coins_button"),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ShoppingBag,
                            contentDescription = "خرید سکه",
                            tint = SaffronGold,
                            modifier = Modifier.size(24.dp),
                        )
                        Column {
                            Text(
                                text = "خرید سکه (کافه بازار)",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "موجودی فعلی: ${formatNumberFa(profile.coins)} سکه",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SaffronGold,
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = SaffronGold,
                    )
                }
            }

            Spacer(Modifier.height(4.dp))
            Text("درباره بازی", style = MaterialTheme.typography.titleMedium, color = SaffronGold)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = AsphaltElevated,
                border = BorderStroke(1.dp, Firoozeh.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "جاده ایران — نسخه سه‌بعدی",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                    )
                    Text(
                        text = "سازنده: احمد شمسایی",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Firoozeh,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(16.dp),
        color = AsphaltElevated,
        border = BorderStroke(1.dp, AsphaltStroke),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                Icon(icon, contentDescription = null, tint = Firoozeh, modifier = Modifier.size(24.dp))
                Column {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
            }
            Switch(
                checked = checked,
                onCheckedChange = { onToggle() },
                colors = SwitchDefaults.colors(checkedThumbColor = AsphaltDeep, checkedTrackColor = Firoozeh),
            )
        }
    }
}
