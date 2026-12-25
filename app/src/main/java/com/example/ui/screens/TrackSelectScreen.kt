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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.GameMode
import com.example.data.IranEnvironment
import com.example.data.local.PlayerProfileEntity
import com.example.ui.theme.AsphaltDeep
import com.example.ui.theme.AsphaltElevated
import com.example.ui.theme.AsphaltStroke
import com.example.ui.theme.Firoozeh
import com.example.ui.theme.GlassCard
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun TrackSelectScreen(
    profile: PlayerProfileEntity,
    onSelectEnv: (IranEnvironment) -> Unit,
    onSelectMode: (GameMode) -> Unit,
    onPlayNow: () -> Unit,
    onBack: () -> Unit,
) {
    val selectedEnv = IranEnvironment.fromId(profile.selectedEnvId)
    val selectedMode = GameMode.fromId(profile.selectedModeId)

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
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(shape = CircleShape, color = GlassCard, border = BorderStroke(1.dp, AsphaltStroke)) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("tracks_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "بازگشت", tint = TextPrimary)
                    }
                }
                Text("انتخاب مسیر و حالت بازی", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    Text(
                        text = "محیط‌های ایرانی",
                        style = MaterialTheme.typography.titleMedium,
                        color = SaffronGold,
                        modifier = Modifier.padding(bottom = 2.dp),
                    )
                }

                items(IranEnvironment.entries, key = { it.id }) { env ->
                    val selected = env == selectedEnv
                    val previewPainter = if (LocalInspectionMode.current) painterResource(env.imageRes) else null
                    Surface(
                        onClick = { onSelectEnv(env) },
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(
                            if (selected) 2.5.dp else 1.dp,
                            if (selected) Firoozeh else AsphaltStroke,
                        ),
                        color = AsphaltElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("track_card_${env.id}"),
                    ) {
                        Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)) {
                            AsyncImage(
                                model = env.imageRes,
                                contentDescription = env.nameFa,
                                placeholder = previewPainter,
                                error = previewPainter,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(20.dp)),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            0.0f to Color.Transparent,
                                            0.45f to AsphaltDeep.copy(alpha = 0.25f),
                                            1.0f to AsphaltDeep.copy(alpha = 0.92f),
                                        )
                                    )
                            )
                            // Top badge
                            Surface(
                                modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
                                shape = RoundedCornerShape(10.dp),
                                color = GlassCard,
                                border = BorderStroke(1.dp, AsphaltStroke),
                            ) {
                                Text(
                                    text = env.badgeFa,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SaffronGold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "انتخاب شده",
                                    tint = Firoozeh,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(12.dp)
                                        .size(28.dp),
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(14.dp),
                            ) {
                                Text(env.nameFa, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                Text(env.subtitleFa, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                        }
                    }
                }

                item {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "حالت مسابقه",
                        style = MaterialTheme.typography.titleMedium,
                        color = SaffronGold,
                    )
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        GameMode.entries.chunked(2).forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                row.forEach { mode ->
                                    val active = mode == selectedMode
                                    Surface(
                                        onClick = { onSelectMode(mode) },
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (active) Firoozeh.copy(alpha = 0.16f) else AsphaltElevated,
                                        border = BorderStroke(
                                            if (active) 2.dp else 1.dp,
                                            if (active) Firoozeh else AsphaltStroke,
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("mode_card_${mode.id}"),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Text(
                                                mode.nameFa,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = if (active) Firoozeh else TextPrimary,
                                            )
                                            Text(
                                                mode.subtitleFa,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextSecondary,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(8.dp)) }
            }

            // Bottom Play CTA
            Button(
                onClick = onPlayNow,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .height(56.dp)
                    .testTag("tracks_play_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Firoozeh, contentColor = AsphaltDeep),
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(26.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    "شروع در ${selectedEnv.nameFa}",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
        }
    }
}
