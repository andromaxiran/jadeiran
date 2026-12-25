package com.example.data

import androidx.annotation.DrawableRes
import com.example.R

enum class CarBodyType {
    PRIDE_131,
    PEUGEOT_206,
    PEUGEOT_405,
    SAINA_S,
    SAMAND_LX,
    PARS_ELX,
    DENA_PLUS,
    NEYSAAN_PICKUP,
}

data class CarSpec(
    val id: String,
    val nameFa: String,
    val badgeFa: String,
    val subtitleFa: String,
    val bodyType: CarBodyType,
    val price: Int,
    val baseSpeed: Float,       // normalized 0.4..1.0 -> maps to max km/h
    val baseAccel: Float,       // normalized 0.4..1.0
    val baseHandling: Float,    // normalized 0.4..1.0
    val baseNitro: Float,       // normalized 0.4..1.0
    val maxKmh: Int,
    val width: Float,
    val length: Float,
    val height: Float,
    val defaultPaintId: String,
    val plateDigits: String,
    val plateLetter: String,
    val plateCode: String,
    val plateCityCode: String,
)

data class CarPaint(
    val id: String,
    val nameFa: String,
    val colorHex: Long,
    val price: Int,
    val metallic: Float = 0.35f,
) {
    val r: Float get() = ((colorHex shr 16) and 0xFF) / 255f
    val g: Float get() = ((colorHex shr 8) and 0xFF) / 255f
    val b: Float get() = (colorHex and 0xFF) / 255f
}

data class RimStyle(
    val id: String,
    val nameFa: String,
    val colorHex: Long,
    val spokeCount: Int,
    val price: Int,
) {
    val r: Float get() = ((colorHex shr 16) and 0xFF) / 255f
    val g: Float get() = ((colorHex shr 8) and 0xFF) / 255f
    val b: Float get() = (colorHex and 0xFF) / 255f
}

enum class IranEnvironment(
    val id: String,
    val nameFa: String,
    val subtitleFa: String,
    val badgeFa: String,
    @DrawableRes val imageRes: Int,
    val skyTopHex: Long,
    val skyHorizonHex: Long,
    val fogHex: Long,
    val groundHex: Long,
    val roadHex: Long,
    val sunDirX: Float,
    val sunDirY: Float,
    val sunDirZ: Float,
    val sunIntensity: Float,
    val ambientIntensity: Float,
    val curbColorAHex: Long,
    val curbColorBHex: Long,
) {
    TEHRAN_HEMMAT(
        id = "tehran_hemmat",
        nameFa = "اتوبان همت تهران",
        subtitleFa = "غروب طلایی پایتخت در کنار برج میلاد و قله دماوند",
        badgeFa = "غروب",
        imageRes = R.drawable.img_env_tehran_1798224823921,
        skyTopHex = 0xFF1A2852,
        skyHorizonHex = 0xFFF28B4E,
        fogHex = 0xFFD9875D,
        groundHex = 0xFF3E3B39,
        roadHex = 0xFF282D36,
        sunDirX = 0.55f,
        sunDirY = 0.48f,
        sunDirZ = -0.68f,
        sunIntensity = 1.05f,
        ambientIntensity = 0.58f,
        curbColorAHex = 0xFFFFB703,
        curbColorBHex = 0xFF1E222A,
    ),
    CHALUS_ROAD(
        id = "chalus_road",
        nameFa = "جاده چالوس",
        subtitleFa = "مسیر کوهستانی و سرسبز البرز با تونل‌های سنگی",
        badgeFa = "روز آفتابی",
        imageRes = R.drawable.img_env_chalus_1798224825254,
        skyTopHex = 0xFF1F74C9,
        skyHorizonHex = 0xFFC5E8FF,
        fogHex = 0xFF9AC9EB,
        groundHex = 0xFF3F6E39,
        roadHex = 0xFF2D333B,
        sunDirX = -0.4f,
        sunDirY = 0.85f,
        sunDirZ = -0.35f,
        sunIntensity = 1.15f,
        ambientIntensity = 0.65f,
        curbColorAHex = 0xFFE63946,
        curbColorBHex = 0xFFF1F5F9,
    ),
    MARANJAB_DESERT(
        id = "maranjab_desert",
        nameFa = "کویر مرنجاب",
        subtitleFa = "رمل‌های طلایی، بادگیرهای سنتی و نخلستان در گرگ‌ومیش",
        badgeFa = "کویر",
        imageRes = R.drawable.img_env_desert_1798224825393,
        skyTopHex = 0xFF3E204E,
        skyHorizonHex = 0xFFFF9B3E,
        fogHex = 0xFFE58C48,
        groundHex = 0xFFC98B49,
        roadHex = 0xFF302B2C,
        sunDirX = 0.25f,
        sunDirY = 0.38f,
        sunDirZ = -0.89f,
        sunIntensity = 1.12f,
        ambientIntensity = 0.56f,
        curbColorAHex = 0xFFE8B45E,
        curbColorBHex = 0xFF47372B,
    );

    companion object {
        fun fromId(id: String): IranEnvironment = entries.firstOrNull { it.id == id } ?: TEHRAN_HEMMAT
    }
}

enum class GameMode(
    val id: String,
    val nameFa: String,
    val subtitleFa: String,
    val scoreMultiplier: Float,
    val isTwoWay: Boolean,
    val timeLimitSec: Int?,
    val isEndless: Boolean,
) {
    ONE_WAY(
        id = "one_way",
        nameFa = "یک‌طرفه",
        subtitleFa = "لایی‌کشی پرسرعت بین ترافیک",
        scoreMultiplier = 1.0f,
        isTwoWay = false,
        timeLimitSec = null,
        isEndless = true,
    ),
    TWO_WAY(
        id = "two_way",
        nameFa = "دوطرفه",
        subtitleFa = "امتیاز دوبرابر در لاین مخالف",
        scoreMultiplier = 1.6f,
        isTwoWay = true,
        timeLimitSec = null,
        isEndless = true,
    ),
    TIME_ATTACK(
        id = "time_attack",
        nameFa = "زمانی",
        subtitleFa = "۹۰ ثانیه برای ثبت بیشترین رکورد",
        scoreMultiplier = 1.25f,
        isTwoWay = false,
        timeLimitSec = 90,
        isEndless = false,
    ),
    FREE_RIDE(
        id = "free_ride",
        nameFa = "رانندگی آزاد",
        subtitleFa = "بدون پایان و بدون برخورد مرگبار",
        scoreMultiplier = 0.5f,
        isTwoWay = false,
        timeLimitSec = null,
        isEndless = false,
    );

    companion object {
        fun fromId(id: String): GameMode = entries.firstOrNull { it.id == id } ?: ONE_WAY
    }
}

enum class CameraMode(val nameFa: String) {
    CHASE("عقب"),
    SPORT("نزدیک"),
    HOOD("کاپوت"),
}

enum class ControlMode(val id: String, val nameFa: String, val subtitleFa: String) {
    BUTTONS("buttons", "دکمه‌های لمسی", "هدایت دقیق با دکمه چپ و راست"),
    TILT("tilt", "چرخش گوشی", "هدایت با شتاب‌سنج و خم کردن گوشی");

    companion object {
        fun fromId(id: String): ControlMode = entries.firstOrNull { it.id == id } ?: BUTTONS
    }
}

object CarCatalog {
    val cars: List<CarSpec> = listOf(
        CarSpec(
            id = "pride_131",
            nameFa = "پراید ۱۳۱",
            badgeFa = "کلاسیک",
            subtitleFa = "سلطان جاده‌ها، سبک و چابک در ترافیک",
            bodyType = CarBodyType.PRIDE_131,
            price = 0,
            baseSpeed = 0.45f,
            baseAccel = 0.48f,
            baseHandling = 0.58f,
            baseNitro = 0.45f,
            maxKmh = 165,
            width = 1.66f,
            length = 3.92f,
            height = 1.38f,
            defaultPaintId = "white",
            plateDigits = "۱۳۱",
            plateLetter = "ب",
            plateCode = "۴۵",
            plateCityCode = "۱۱",
        ),
        CarSpec(
            id = "peugeot_206",
            nameFa = "پژو ۲۰۶ تیپ ۵",
            badgeFa = "هاچ‌بک",
            subtitleFa = "تیز و اسپرت، استاد لایی‌کشی در اتوبان",
            bodyType = CarBodyType.PEUGEOT_206,
            price = 1200,
            baseSpeed = 0.62f,
            baseAccel = 0.66f,
            baseHandling = 0.78f,
            baseNitro = 0.58f,
            maxKmh = 195,
            width = 1.72f,
            length = 3.84f,
            height = 1.40f,
            defaultPaintId = "silver",
            plateDigits = "۲۰۶",
            plateLetter = "س",
            plateCode = "۷۸",
            plateCityCode = "۷۷",
        ),
        CarSpec(
            id = "saina_s",
            nameFa = "ساینا S",
            badgeFa = "مدرن",
            subtitleFa = "طراحی به‌روز با تعادل عالی در پیچ‌ها",
            bodyType = CarBodyType.SAINA_S,
            price = 2200,
            baseSpeed = 0.60f,
            baseAccel = 0.64f,
            baseHandling = 0.72f,
            baseNitro = 0.62f,
            maxKmh = 190,
            width = 1.74f,
            length = 4.18f,
            height = 1.44f,
            defaultPaintId = "carbon_blue",
            plateDigits = "۵۱۸",
            plateLetter = "د",
            plateCode = "۳۹",
            plateCityCode = "۸۸",
        ),
        CarSpec(
            id = "peugeot_405",
            nameFa = "پژو ۴۰۵ GLX",
            badgeFa = "خاطره‌انگیز",
            subtitleFa = "پایداری فوق‌العاده در سرعت‌های بالای جاده‌ای",
            bodyType = CarBodyType.PEUGEOT_405,
            price = 3200,
            baseSpeed = 0.70f,
            baseAccel = 0.68f,
            baseHandling = 0.70f,
            baseNitro = 0.66f,
            maxKmh = 205,
            width = 1.78f,
            length = 4.38f,
            height = 1.41f,
            defaultPaintId = "graphite",
            plateDigits = "۴۰۵",
            plateLetter = "ص",
            plateCode = "۱۲",
            plateCityCode = "۵۵",
        ),
        CarSpec(
            id = "samand_lx",
            nameFa = "سمند LX",
            badgeFa = "ملی",
            subtitleFa = "بدنه مستحکم و شتاب مطمئن برای جاده‌های ایران",
            bodyType = CarBodyType.SAMAND_LX,
            price = 4500,
            baseSpeed = 0.74f,
            baseAccel = 0.72f,
            baseHandling = 0.74f,
            baseNitro = 0.72f,
            maxKmh = 212,
            width = 1.80f,
            length = 4.46f,
            height = 1.46f,
            defaultPaintId = "gold",
            plateDigits = "۶۷۲",
            plateLetter = "ق",
            plateCode = "۵۸",
            plateCityCode = "۴۴",
        ),
        CarSpec(
            id = "pars_elx",
            nameFa = "پژو پارس ELX",
            badgeFa = "سلطان",
            subtitleFa = "ترکیب وقار، شتاب انفجاری و هندلینگ افسانه‌ای",
            bodyType = CarBodyType.PARS_ELX,
            price = 6800,
            baseSpeed = 0.86f,
            baseAccel = 0.84f,
            baseHandling = 0.84f,
            baseNitro = 0.84f,
            maxKmh = 228,
            width = 1.80f,
            length = 4.48f,
            height = 1.40f,
            defaultPaintId = "black",
            plateDigits = "۹۹۸",
            plateLetter = "ع",
            plateCode = "۲۲",
            plateCityCode = "۶۶",
        ),
        CarSpec(
            id = "dena_plus",
            nameFa = "دنا پلاس توربو",
            badgeFa = "توربو",
            subtitleFa = "پرچمدار پرقدرت با توربوشارژ و نیترو دوبرابر",
            bodyType = CarBodyType.DENA_PLUS,
            price = 9800,
            baseSpeed = 0.96f,
            baseAccel = 0.94f,
            baseHandling = 0.90f,
            baseNitro = 0.95f,
            maxKmh = 248,
            width = 1.84f,
            length = 4.54f,
            height = 1.43f,
            defaultPaintId = "crimson",
            plateDigits = "۷۵۵",
            plateLetter = "ط",
            plateCode = "۹۱",
            plateCityCode = "۹۹",
        ),
    )

    val paints: List<CarPaint> = listOf(
        CarPaint("white", "سفید یخچالی", 0xFFF2F5F8, price = 0, metallic = 0.25f),
        CarPaint("black", "مشکی پرکلاغی", 0xFF1A1E24, price = 0, metallic = 0.55f),
        CarPaint("silver", "نقره‌ای متالیک", 0xFFB8C2CE, price = 150, metallic = 0.65f),
        CarPaint("graphite", "نوک‌مدادی", 0xFF49525E, price = 250, metallic = 0.55f),
        CarPaint("carbon_blue", "آبی کاربنی", 0xFF164A8A, price = 350, metallic = 0.60f),
        CarPaint("turquoise", "فیروزه‌ای ایران", 0xFF00A896, price = 400, metallic = 0.60f),
        CarPaint("crimson", "زرشکی متالیک", 0xFF8C1D2C, price = 450, metallic = 0.55f),
        CarPaint("gold", "طلایی صدف", 0xFFCFA146, price = 500, metallic = 0.65f),
        CarPaint("race_red", "قرمز مسابقه‌ای", 0xFFD92638, price = 600, metallic = 0.50f),
    )

    val rims: List<RimStyle> = listOf(
        RimStyle("stock", "فابریک", 0xFF9BA6B5, spokeCount = 5, price = 0),
        RimStyle("sport_silver", "اسپرت نقره‌ای", 0xFFDCE4EE, spokeCount = 6, price = 250),
        RimStyle("dark_alloy", "رینگ دودی", 0xFF39414C, spokeCount = 7, price = 400),
        RimStyle("bbs_gold", "طلایی مسابقه‌ای", 0xFFE6B645, spokeCount = 8, price = 650),
    )

    fun carById(id: String): CarSpec = cars.firstOrNull { it.id == id } ?: cars.first()
    fun paintById(id: String): CarPaint = paints.firstOrNull { it.id == id } ?: paints.first()
    fun rimById(id: String): RimStyle = rims.firstOrNull { it.id == id } ?: rims.first()
}

fun Int.toPersianDigits(): String = this.toString().toPersianDigits()
fun Long.toPersianDigits(): String = this.toString().toPersianDigits()

fun String.toPersianDigits(): String {
    val map = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
    val sb = StringBuilder(length)
    for (ch in this) {
        if (ch in '0'..'9') {
            sb.append(map[ch - '0'])
        } else {
            sb.append(ch)
        }
    }
    return sb.toString()
}

fun formatNumberFa(value: Int): String {
    val formatted = "%,d".format(java.util.Locale.US, value).replace(',', '٬')
    return formatted.toPersianDigits()
}

fun formatDistanceFa(meters: Int): String {
    return if (meters >= 1000) {
        val km = meters / 1000f
        ("%.1f".format(java.util.Locale.US, km).replace('.', '/')).toPersianDigits() + " کم"
    } else {
        "${meters.toPersianDigits()} متر"
    }
}
