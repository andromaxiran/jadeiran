package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CameraMode
import com.example.data.CarCatalog
import com.example.data.IranEnvironment
import com.example.data.formatNumberFa
import com.example.data.local.CarStateEntity
import com.example.data.local.GameRepository
import com.example.data.local.PlayerProfileEntity
import com.example.data.toPersianDigits
import com.example.engine.GameSimulation
import com.example.engine.RenderSceneMode
import com.example.ui.components.CoinBadge
import com.example.ui.components.GameGLView
import com.example.ui.components.IranianLicensePlate
import com.example.ui.components.StatMeterRow
import com.example.ui.effectiveStats
import com.example.ui.theme.AsphaltDeep
import com.example.ui.theme.AsphaltElevated
import com.example.ui.theme.AsphaltStroke
import com.example.ui.theme.AsphaltSurface
import com.example.ui.theme.Firoozeh
import com.example.ui.theme.GlassCard
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun GarageScreen(
    simulation: GameSimulation,
    profile: PlayerProfileEntity,
    previewCarId: String,
    carState: CarStateEntity,
    showroomCarKey: String,
    carStatesMap: Map<String, CarStateEntity>,
    onBack: () -> Unit,
    onSelectPreviewCar: (String) -> Unit,
    onBuyOrSelectCar: (String) -> Unit,
    onApplyPaint: (String, String) -> Unit,
    onApplyRim: (String, String) -> Unit,
    onRideHeightChange: (String, Float) -> Unit,
    onUpgrade: (String, String) -> Unit,
    onPlayNow: () -> Unit,
    onOpenStore: () -> Unit,
) {
    val car = CarCatalog.carById(previewCarId)
    val isEquipped = profile.selectedCarId == previewCarId
    val env = IranEnvironment.fromId(profile.selectedEnvId)
    val stats = car.effectiveStats(carState)
    var selectedTab by remember { mutableIntStateOf(0) } // 0=cars, 1=paint/rims, 2=tuning/height

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AsphaltDeep)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        // Top 3D interactive showroom (drag finger to rotate 360°)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.47f),
        ) {
            GameGLView(
                simulation = simulation,
                sceneMode = RenderSceneMode.SHOWROOM,
                showroomCarKey = showroomCarKey,
                showroomEnv = env,
                cameraMode = CameraMode.CHASE,
                interactiveRotate = true,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(listOf(Color.Transparent, AsphaltDeep))
                    )
            )

            // Header bar overlay
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(shape = CircleShape, color = GlassCard, border = BorderStroke(1.dp, AsphaltStroke)) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("garage_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "بازگشت",
                            tint = TextPrimary,
                        )
                    }
                }
                Text(
                    text = "گاراژ خودروهای ایرانی",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                )
                CoinBadge(coins = profile.coins, onClick = onOpenStore)
            }

            // Car title & Iranian plate bottom overlay
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = car.nameFa,
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary,
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Firoozeh.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, Firoozeh.copy(alpha = 0.5f)),
                        ) {
                            Text(
                                text = car.badgeFa,
                                style = MaterialTheme.typography.labelSmall,
                                color = Firoozeh,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                    Text(
                        text = car.subtitleFa,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                }
                IranianLicensePlate(car = car)
            }
        }

        // Bottom customization panel
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.53f),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = AsphaltSurface,
            border = BorderStroke(1.dp, AsphaltStroke),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Tabs
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    GarageTab("خودروها", Icons.Rounded.DirectionsCar, selectedTab == 0, { selectedTab = 0 }, Modifier.weight(1f))
                    GarageTab("رنگ و رینگ", Icons.Rounded.Palette, selectedTab == 1, { selectedTab = 1 }, Modifier.weight(1f))
                    GarageTab("تیونینگ", Icons.Rounded.Tune, selectedTab == 2, { selectedTab = 2 }, Modifier.weight(1f))
                }

                Spacer(Modifier.height(10.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    when (selectedTab) {
                        0 -> {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(vertical = 4.dp),
                            ) {
                                items(CarCatalog.cars, key = { it.id }) { item ->
                                    val st = carStatesMap[item.id]
                                    val unlocked = st?.unlocked == true || item.price == 0
                                    val selected = item.id == previewCarId
                                    Surface(
                                        onClick = { onSelectPreviewCar(item.id) },
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (selected) Firoozeh.copy(alpha = 0.16f) else AsphaltElevated,
                                        border = BorderStroke(
                                            if (selected) 2.dp else 1.dp,
                                            if (selected) Firoozeh else AsphaltStroke,
                                        ),
                                        modifier = Modifier.width(126.dp),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    text = item.badgeFa,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (selected) Firoozeh else TextSecondary,
                                                )
                                                Icon(
                                                    imageVector = if (unlocked) Icons.Rounded.Check else Icons.Rounded.Lock,
                                                    contentDescription = null,
                                                    tint = if (unlocked) Firoozeh else SaffronGold,
                                                    modifier = Modifier.size(15.dp),
                                                )
                                            }
                                            Text(
                                                text = item.nameFa,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = TextPrimary,
                                                maxLines = 1,
                                            )
                                            Text(
                                                text = if (unlocked) {
                                                    if (profile.selectedCarId == item.id) "در حال استفاده" else "آزاد شده"
                                                } else {
                                                    "${formatNumberFa(item.price)} سکه"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (unlocked) Firoozeh else SaffronGold,
                                            )
                                        }
                                    }
                                }
                            }

                            // Performance bars
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(AsphaltElevated)
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                StatMeterRow("شتاب", stats[0], Firoozeh)
                                StatMeterRow("سرعت", stats[1], SaffronGold)
                                StatMeterRow("کنترل", stats[2], Color(0xFF4CC9F0))
                                StatMeterRow("نیترو", stats[3], Color(0xFFFF6B6B))
                            }
                        }

                        1 -> {
                            Text("رنگ بدنه", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            val ownedPaints = carState.ownedPaints()
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(CarCatalog.paints, key = { it.id }) { paint ->
                                    val isOwned = paint.id in ownedPaints
                                    val active = carState.paintId == paint.id
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onApplyPaint(car.id, paint.id) }
                                            .padding(4.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .background(Color(paint.colorHex))
                                                .border(
                                                    width = if (active) 3.dp else 1.5.dp,
                                                    color = if (active) Firoozeh else AsphaltStroke,
                                                    shape = CircleShape,
                                                ),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (active) {
                                                Icon(
                                                    Icons.Rounded.Check,
                                                    contentDescription = "انتخاب شده",
                                                    tint = if (paint.id == "white" || paint.id == "silver") AsphaltDeep else Color.White,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = if (isOwned) paint.nameFa.split(" ").first() else "${formatNumberFa(paint.price)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isOwned) TextSecondary else SaffronGold,
                                        )
                                    }
                                }
                            }

                            Text("رینگ اسپرت", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            val ownedRims = carState.ownedRims()
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(CarCatalog.rims, key = { it.id }) { rim ->
                                    val isOwned = rim.id in ownedRims
                                    val active = carState.rimId == rim.id
                                    Surface(
                                        onClick = { onApplyRim(car.id, rim.id) },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (active) Firoozeh.copy(alpha = 0.16f) else AsphaltElevated,
                                        border = BorderStroke(if (active) 2.dp else 1.dp, if (active) Firoozeh else AsphaltStroke),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(rim.colorHex))
                                                    .border(2.dp, AsphaltDeep, CircleShape)
                                            )
                                            Column {
                                                Text(rim.nameFa, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                                Text(
                                                    if (isOwned) "دارید" else "${formatNumberFa(rim.price)} سکه",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isOwned) Firoozeh else SaffronGold,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        2 -> {
                            // Classic Iranian Car Culture: کف‌خواب Ride Height Slider!
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(AsphaltElevated)
                                    .padding(12.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text("ارتفاع (کف‌خواب)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text(
                                        text = when {
                                            carState.rideHeightLower > 0.75f -> "کف‌خواب کامل"
                                            carState.rideHeightLower > 0.35f -> "اسپرت"
                                            else -> "فابریک"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = SaffronGold,
                                    )
                                }
                                Slider(
                                    value = carState.rideHeightLower,
                                    onValueChange = { onRideHeightChange(car.id, it) },
                                    colors = SliderDefaults.colors(
                                        thumbColor = SaffronGold,
                                        activeTrackColor = Firoozeh,
                                    ),
                                )
                            }

                            UpgradeRow("موتور و شتاب", carState.engineLevel, carState.unlocked) { onUpgrade(car.id, "engine") }
                            UpgradeRow("حداکثر سرعت", carState.speedLevel, carState.unlocked) { onUpgrade(car.id, "speed") }
                            UpgradeRow("فرمان و کنترل", carState.handlingLevel, carState.unlocked) { onUpgrade(car.id, "handling") }
                            UpgradeRow("ظرفیت نیترو", carState.nitroLevel, carState.unlocked) { onUpgrade(car.id, "nitro") }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Bottom action button (Buy / Select / Race Now) + Coin Store shortcut
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val stackActions = maxWidth < 330.dp
                    if (stackActions) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = {
                                    if (carState.unlocked && isEquipped) onPlayNow() else onBuyOrSelectCar(car.id)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("garage_primary_action_button"),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (!carState.unlocked) SaffronGold else Firoozeh,
                                    contentColor = AsphaltDeep,
                                ),
                            ) {
                                Icon(
                                    imageVector = when {
                                        !carState.unlocked -> Icons.Rounded.Lock
                                        isEquipped -> Icons.Rounded.PlayArrow
                                        else -> Icons.Rounded.Check
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = when {
                                        !carState.unlocked -> "خرید (${formatNumberFa(car.price)})"
                                        isEquipped -> "شروع مسابقه"
                                        else -> "انتخاب خودرو"
                                    },
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Surface(
                                onClick = onOpenStore,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("garage_buy_coins_button"),
                                shape = RoundedCornerShape(14.dp),
                                color = SaffronGold.copy(alpha = 0.14f),
                                border = BorderStroke(1.5.dp, SaffronGold.copy(alpha = 0.75f)),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ShoppingBag,
                                        contentDescription = "خرید سکه",
                                        tint = SaffronGold,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "خرید سکه",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = SaffronGold,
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
                                onClick = {
                                    if (carState.unlocked && isEquipped) onPlayNow() else onBuyOrSelectCar(car.id)
                                },
                                modifier = Modifier
                                    .weight(1.3f)
                                    .height(52.dp)
                                    .testTag("garage_primary_action_button"),
                                shape = RoundedCornerShape(16.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (!carState.unlocked) SaffronGold else Firoozeh,
                                    contentColor = AsphaltDeep,
                                ),
                            ) {
                                Icon(
                                    imageVector = when {
                                        !carState.unlocked -> Icons.Rounded.Lock
                                        isEquipped -> Icons.Rounded.PlayArrow
                                        else -> Icons.Rounded.Check
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = when {
                                        !carState.unlocked -> "خرید (${formatNumberFa(car.price)})"
                                        isEquipped -> "شروع مسابقه"
                                        else -> "انتخاب خودرو"
                                    },
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            Surface(
                                onClick = onOpenStore,
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("garage_buy_coins_button"),
                                shape = RoundedCornerShape(16.dp),
                                color = SaffronGold.copy(alpha = 0.14f),
                                border = BorderStroke(1.5.dp, SaffronGold.copy(alpha = 0.75f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ShoppingBag,
                                        contentDescription = "خرید سکه",
                                        tint = SaffronGold,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = "خرید سکه",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = SaffronGold,
                                        maxLines = 1,
                                        softWrap = false,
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
private fun GarageTab(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) Firoozeh else AsphaltElevated,
        border = BorderStroke(1.dp, if (selected) Firoozeh else AsphaltStroke),
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) AsphaltDeep else TextSecondary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) AsphaltDeep else TextPrimary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun UpgradeRow(
    label: String,
    level: Int,
    unlocked: Boolean,
    onUpgrade: () -> Unit,
) {
    val cost = GameRepository.upgradeCost(level)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(AsphaltElevated)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Speed, contentDescription = null, tint = Firoozeh, modifier = Modifier.size(16.dp))
                Text(label, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (i in 0 until 3) {
                    Box(
                        modifier = Modifier
                            .size(width = 24.dp, height = 6.dp)
                            .clip(CircleShape)
                            .background(if (i < level) Firoozeh else AsphaltStroke)
                    )
                }
            }
        }
        Surface(
            onClick = { if (unlocked && level < 3) onUpgrade() },
            enabled = unlocked && level < 3,
            shape = RoundedCornerShape(10.dp),
            color = if (level >= 3) AsphaltStroke else if (unlocked) SaffronGold else AsphaltStroke,
            modifier = Modifier.height(48.dp),
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = when {
                        !unlocked -> "قفل"
                        level >= 3 -> "حداکثر"
                        else -> "${formatNumberFa(cost)} سکه"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (unlocked && level < 3) AsphaltDeep else TextSecondary,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
