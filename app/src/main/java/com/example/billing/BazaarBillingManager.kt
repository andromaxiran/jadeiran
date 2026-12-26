package com.example.billing

import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.result.ActivityResultRegistry
import com.example.BuildConfig
import ir.cafebazaar.poolakey.Connection
import ir.cafebazaar.poolakey.Payment
import ir.cafebazaar.poolakey.config.PaymentConfiguration
import ir.cafebazaar.poolakey.config.SecurityCheck
import ir.cafebazaar.poolakey.entity.PurchaseInfo
import ir.cafebazaar.poolakey.request.PurchaseRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

data class CoinPack(
    val sku: String,
    val coins: Int,
    val titleFa: String,
    val priceTomanFa: String,
    val badgeFa: String? = null,
)

enum class BillingStatus {
    IDLE,
    CONNECTING,
    READY,
    PURCHASING,
    NOT_CONFIGURED,
    BAZAAR_NOT_INSTALLED,
    ERROR,
}

data class BillingUiState(
    val status: BillingStatus = BillingStatus.IDLE,
    val messageFa: String? = null,
    val busySku: String? = null,
)

/**
 * Real Cafe Bazaar In-App Billing integration built on Poolakey 2.2.0.
 * Reads the RSA public key exclusively from BuildConfig.BAZAAR_PUBLIC_KEY (configured via
 * the AI Studio Secrets panel), enforces local RSA signature verification via
 * SecurityCheck.Enable, and credits coins strictly after both purchase verification and
 * Cafe Bazaar consumption succeed.
 */
class BazaarBillingManager(
    context: Context,
    private val onCoinsPurchased: (coins: Int, packTitleFa: String) -> Unit,
) {
    private val appContext = context.applicationContext
    private var payment: Payment? = null
    private var connection: Connection? = null
    private val creditedTokens = HashSet<String>()

    private val _state = MutableStateFlow(BillingUiState())
    val state: StateFlow<BillingUiState> = _state.asStateFlow()

    val packs: List<CoinPack> = COIN_PACKS

    private fun readConfiguredPublicKey(): String {
        val raw = BuildConfig.BAZAAR_PUBLIC_KEY.trim()
        return if (raw.isEmpty() || raw == PLACEHOLDER_KEY) "" else raw
    }

    fun ensureConnected() {
        val rsaKey = readConfiguredPublicKey()
        if (rsaKey.isEmpty()) {
            _state.value = BillingUiState(
                status = BillingStatus.NOT_CONFIGURED,
                messageFa = "کلید عمومی کافه بازار (BAZAAR_PUBLIC_KEY) هنوز در بخش Secrets تنظیم نشده است.",
            )
            return
        }

        if (!isBazaarInstalled()) {
            _state.value = BillingUiState(
                status = BillingStatus.BAZAAR_NOT_INSTALLED,
                messageFa = "اپلیکیشن کافه بازار روی این دستگاه نصب نیست.",
            )
            return
        }

        if (_state.value.status == BillingStatus.READY || _state.value.status == BillingStatus.CONNECTING) {
            return
        }

        _state.value = BillingUiState(status = BillingStatus.CONNECTING)

        val pay = payment ?: Payment(
            context = appContext,
            config = PaymentConfiguration(
                localSecurityCheck = SecurityCheck.Enable(rsaPublicKey = rsaKey),
            ),
        ).also { payment = it }

        connection = pay.connect {
            connectionSucceed {
                _state.value = BillingUiState(status = BillingStatus.READY)
                recoverUnconsumedPurchases(pay)
            }
            connectionFailed {
                _state.value = BillingUiState(
                    status = BillingStatus.ERROR,
                    messageFa = "اتصال به سرویس پرداخت کافه بازار برقرار نشد.",
                )
            }
            disconnected {
                if (_state.value.status != BillingStatus.NOT_CONFIGURED) {
                    _state.value = BillingUiState(
                        status = BillingStatus.IDLE,
                        messageFa = "اتصال به کافه بازار قطع شد.",
                    )
                }
            }
        }
    }

    fun launchPurchase(
        registry: ActivityResultRegistry,
        pack: CoinPack,
    ) {
        val rsaKey = readConfiguredPublicKey()
        if (rsaKey.isEmpty()) {
            _state.value = BillingUiState(
                status = BillingStatus.NOT_CONFIGURED,
                messageFa = "برای فعال‌سازی خرید واقعی، کلید RSA کافه بازار را در تنظیمات Secrets وارد کنید.",
            )
            return
        }
        if (!isBazaarInstalled()) {
            _state.value = BillingUiState(
                status = BillingStatus.BAZAAR_NOT_INSTALLED,
                messageFa = "برای خرید سکه، اپلیکیشن کافه بازار باید نصب باشد.",
            )
            return
        }
        val pay = payment
        if (pay == null || _state.value.status != BillingStatus.READY) {
            ensureConnected()
            _state.value = _state.value.copy(
                messageFa = "در حال اتصال به کافه بازار... چند لحظه دیگر دوباره تلاش کنید.",
            )
            return
        }

        val payload = "jadeiran_${pack.sku}_${UUID.randomUUID()}"
        _state.value = BillingUiState(status = BillingStatus.PURCHASING, busySku = pack.sku)

        pay.purchaseProduct(
            registry = registry,
            request = PurchaseRequest(
                productId = pack.sku,
                payload = payload,
            ),
        ) {
            purchaseFlowBegan {
                _state.value = BillingUiState(status = BillingStatus.PURCHASING, busySku = pack.sku)
            }
            failedToBeginFlow {
                _state.value = BillingUiState(
                    status = BillingStatus.READY,
                    messageFa = "باز کردن صفحه پرداخت کافه بازار ناموفق بود.",
                )
            }
            purchaseSucceed { info ->
                if (info.payload == payload && info.productId == pack.sku) {
                    consumeAndCredit(pay, info)
                } else {
                    _state.value = BillingUiState(
                        status = BillingStatus.READY,
                        messageFa = "اطلاعات خرید با سفارش مطابقت نداشت.",
                    )
                }
            }
            purchaseCanceled {
                _state.value = BillingUiState(
                    status = BillingStatus.READY,
                    messageFa = "خرید لغو شد.",
                )
            }
            purchaseFailed {
                _state.value = BillingUiState(
                    status = BillingStatus.READY,
                    messageFa = "تراکنش پرداخت ناموفق بود.",
                )
            }
        }
    }

    private fun recoverUnconsumedPurchases(pay: Payment) {
        pay.getPurchasedProducts {
            querySucceed { purchasedList ->
                for (info in purchasedList) {
                    if (PACK_BY_SKU.containsKey(info.productId)) {
                        consumeAndCredit(pay, info)
                    }
                }
            }
            queryFailed {
                // Non-fatal; next reconnect will retry recovery
            }
        }
    }

    private fun consumeAndCredit(pay: Payment, info: PurchaseInfo) {
        val pack = PACK_BY_SKU[info.productId] ?: run {
            _state.value = BillingUiState(status = BillingStatus.READY)
            return
        }
        val token = info.purchaseToken
        if (token.isBlank() || token in creditedTokens) {
            _state.value = BillingUiState(status = BillingStatus.READY)
            return
        }

        pay.consumeProduct(purchaseToken = token) {
            consumeSucceed {
                if (creditedTokens.add(token)) {
                    onCoinsPurchased(pack.coins, pack.titleFa)
                    _state.value = BillingUiState(
                        status = BillingStatus.READY,
                        messageFa = "${pack.titleFa} با موفقیت به حساب شما اضافه شد!",
                    )
                } else {
                    _state.value = BillingUiState(status = BillingStatus.READY)
                }
            }
            consumeFailed {
                _state.value = BillingUiState(
                    status = BillingStatus.READY,
                    messageFa = "ثبت مصرف خرید ناموفق بود؛ در اتصال بعدی بازیابی می‌شود.",
                )
            }
        }
    }

    private fun isBazaarInstalled(): Boolean {
        return try {
            appContext.packageManager.getPackageInfo(BAZAAR_PACKAGE, PackageManager.GET_ACTIVITIES)
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun release() {
        try {
            connection?.disconnect()
        } catch (_: Throwable) {
        }
        connection = null
    }

    companion object {
        private const val BAZAAR_PACKAGE = "com.farsitel.bazaar"
        private const val PLACEHOLDER_KEY = "YOUR_BAZAAR_RSA_PUBLIC_KEY"

        val COIN_PACKS = listOf(
            CoinPack("coins_500", 500, "۵۰۰ سکه", "۲۹٬۰۰۰ تومان"),
            CoinPack("coins_1500", 1500, "۱٬۵۰۰ سکه", "۶۹٬۰۰۰ تومان", badgeFa = "پرطرفدار"),
            CoinPack("coins_4000", 4000, "۴٬۰۰۰ سکه", "۱۴۹٬۰۰۰ تومان", badgeFa = "پیشنهاد ویژه"),
            CoinPack("coins_10000", 10000, "۱۰٬۰۰۰ سکه", "۲۹۹٬۰۰۰ تومان", badgeFa = "به‌صرفه‌ترین"),
        )

        private val PACK_BY_SKU = COIN_PACKS.associateBy { it.sku }
    }
}
