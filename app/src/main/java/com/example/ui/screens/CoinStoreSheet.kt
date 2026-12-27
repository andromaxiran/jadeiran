package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.billing.BillingStatus
import com.example.billing.BillingUiState
import com.example.billing.CoinPack
import com.example.data.formatNumberFa
import com.example.ui.theme.AsphaltDeep
import com.example.ui.theme.AsphaltElevated
import com.example.ui.theme.AsphaltStroke
import com.example.ui.theme.BrakeRed
import com.example.ui.theme.Firoozeh
import com.example.ui.theme.GlassCard
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoinStoreSheet(
    currentCoins: Int,
    packs: List<CoinPack>,
    billingState: BillingUiState,
    onBuyPack: (CoinPack) -> Unit,
    onRetryConnect: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = AsphaltDeep,
        contentColor = TextPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 18.dp, vertical = 6.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = SaffronGold.copy(alpha = 0.16f),
                        modifier = Modifier.size(42.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.ShoppingBag, null, tint = SaffronGold, modifier = Modifier.size(22.dp))
                        }
                    }
                    Column {
                        Text(
                            text = "فروشگاه سکه",
                            style = MaterialTheme.typography.headlineSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            text = "موجودی فعلی: ${formatNumberFa(currentCoins)} سکه",
                            style = MaterialTheme.typography.labelMedium,
                            color = SaffronGold,
                        )
                    }
                }
                Surface(shape = CircleShape, color = GlassCard, border = BorderStroke(1.dp, AsphaltStroke)) {
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_store_button")) {
                        Icon(Icons.Rounded.Close, contentDescription = "بستن", tint = TextPrimary)
                    }
                }
            }

            // Status / Setup Banner
            if (billingState.messageFa != null) {
                val isError = billingState.status == BillingStatus.NOT_CONFIGURED ||
                    billingState.status == BillingStatus.BAZAAR_NOT_INSTALLED ||
                    billingState.status == BillingStatus.ERROR
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isError) BrakeRed.copy(alpha = 0.12f) else Firoozeh.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, if (isError) BrakeRed.copy(alpha = 0.45f) else Firoozeh.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = if (isError) Icons.Rounded.Info else Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = if (isError) BrakeRed else Firoozeh,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = billingState.messageFa,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        if (billingState.status == BillingStatus.ERROR || billingState.status == BillingStatus.BAZAAR_NOT_INSTALLED) {
                            Surface(
                                onClick = onRetryConnect,
                                modifier = Modifier.minimumInteractiveComponentSize(),
                                shape = RoundedCornerShape(8.dp),
                                color = Firoozeh,
                            ) {
                                Text(
                                    text = "تلاش مجدد",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AsphaltDeep,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Coin Packs
            packs.forEach { pack ->
                val isBusy = billingState.busySku == pack.sku
                val isHighlight = pack.badgeFa != null
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = AsphaltElevated,
                    border = BorderStroke(
                        width = if (isHighlight) 1.5.dp else 1.dp,
                        color = if (pack.sku == "coins_10000") SaffronGold.copy(alpha = 0.75f)
                        else if (isHighlight) Firoozeh.copy(alpha = 0.55f)
                        else AsphaltStroke,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SaffronGold.copy(alpha = 0.14f),
                                modifier = Modifier.size(44.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.MonetizationOn,
                                        contentDescription = null,
                                        tint = SaffronGold,
                                        modifier = Modifier.size(26.dp),
                                    )
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = pack.titleFa,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.ExtraBold,
                                    )
                                    if (pack.badgeFa != null) {
                                        Box(
                                            modifier = Modifier
                                                .background(
                                                    if (pack.sku == "coins_10000") SaffronGold else Firoozeh,
                                                    RoundedCornerShape(6.dp),
                                                )
                                                .padding(horizontal = 6.dp, vertical = 2.dp),
                                        ) {
                                            Text(
                                                text = pack.badgeFa,
                                                fontSize = 10.sp,
                                                color = AsphaltDeep,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "بسته قابل‌مصرف کافه بازار",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                )
                            }
                        }

                        Spacer(Modifier.width(8.dp))

                        Button(
                            onClick = { onBuyPack(pack) },
                            enabled = billingState.busySku == null,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (pack.sku == "coins_10000") SaffronGold else Firoozeh,
                                contentColor = AsphaltDeep,
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("buy_pack_${pack.sku}"),
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(
                                    color = AsphaltDeep,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp),
                                )
                            } else {
                                Text(
                                    text = pack.priceTomanFa,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp,
                                )
                            }
                        }
                    }
                }
            }

            // Secure payment & creator footer
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.VerifiedUser, null, tint = Firoozeh, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "پرداخت امن کافه بازار • سازنده: احمد شمسایی",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                )
            }
        }
    }
}
