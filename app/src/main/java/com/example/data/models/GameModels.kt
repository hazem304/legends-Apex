package com.example.data.models

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class CarClass(val label: String, val badgeHex: String) {
    D("D", "#00E676"),
    C("C", "#00E5FF"),
    B("B", "#FF9100"),
    A("A", "#E040FB"),
    S("S", "#FF1744")
}

enum class ControlMode(val arabicLabel: String, val subtitle: String) {
    TILT_TAP("إمالة ولمس (كلاسيك)", "إمالة الهاتف للتوجيه، يسار للفرامل، يمين للنيترو"),
    BUTTONS("أزرار Asphalt 8", "توجيه يسار مع دريفت، وقوس نيترو/درع/360° يمين"),
    TOUCH_DRIVE("القيادة الذكية", "توجيه تلقائي للمسار للتركيز على الدريفت والنيترو")
}

enum class FinishType(val arabicLabel: String) {
    CLEARCOAT("معدني لامع"),
    CARBON("ألياف كربون"),
    MATTE("مطفي رياضي")
}

enum class RimStyle(val arabicLabel: String) {
    FORGED_SPLIT("مزدوج مطروق"),
    TURBINE_AERO("توربيني انسيابي"),
    CENTER_LOCK("قفل مركزي GT"),
    CARBON_BLADE("شفرات كربون")
}

enum class ExhaustTone(val arabicLabel: String) {
    V8_MUSCLE("V8 عضلات"),
    V10_SCREAMER("V10 حاد"),
    V12_SYMPHONY("V12 سيمفونية"),
    ELECTRIC_HYPER("هايبر كهربائي")
}

enum class EventMode(val arabicLabel: String, val badge: String, val description: String) {
    CLASSIC("سباق كلاسيكي", "8 متسابقين", "تصدر اللفة وحطم الخصوم للفوز"),
    INFECTED("العدوى", "نيترو لا نهائي", "طاقة خضراء متوهجة مع نيترو مستمر"),
    ELIMINATION("الإقصاء", "كل 20 ثانية", "يتم إقصاء صاحب المركز الأخير باستمرار"),
    GATE_DRIFT("تحطيم البوابات", "مضاعف دريفت", "اعبر البوابات الضوئية أثناء الانزلاق"),
    HOT_PURSUIT("مطاردة الشرطة", "خطورة 1–5", "اهرب من الدوريات وتجنب المسامير"),
    TIME_ATTACK("تحدي الشبح", "أفضل توقيت", "نافس النسخة الشبحية لرقمك القياسي"),
    GRAND_PRIX("الجائزة الكبرى", "كأس البطولة", "مواجهة النخبة بمكافآت مضاعفة")
}

enum class CameraMode(val arabicLabel: String) {
    CHASE("مطاردة ديناميكية"),
    COCKPIT("مقصورة داخلية"),
    CINEMATIC("سينمائية"),
    LOOK_BACK("نظرة خلفية")
}

enum class BodySilhouette {
    BUGATTI_CHIRON,
    BUGATTI_BOLIDE,
    KOENIGSEGG_JESKO,
    PAGANI_HUAYRA,
    LAMBORGHINI_REVUELTO,
    FERRARI_SF90,
    MCLAREN_765LT,
    PORSCHE_GT3RS,
    ASTON_VALKYRIE,
    NISSAN_GTR_R35,
    CORVETTE_Z06,
    BMW_M3_GTR,
    BMW_M4_COMP,
    MUSTANG_GT500,
    DODGE_HELLCAT
}

@Keep
@IgnoreExtraProperties
data class PlayerProfile(
    val userId: String = "",
    val displayName: String = "سائق الأساطير",
    val coins: Long = 65000L,
    val tokens: Long = 240L,
    val level: Long = 1L,
    val xp: Long = 0L,
    val selectedCarId: String = "bmw_m3_gtr",
    val controlMode: String = ControlMode.BUTTONS.name,
    val controlScale: Double = 1.0,
    val controlOpacity: Double = 0.88,
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val bestScore: Long = 0L,
    val totalTakedowns: Long = 0L,
    val totalRaces: Long = 0L,
    val totalWins: Long = 0L,
    val lastWheelSpinDate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedControlMode(): ControlMode =
        enumValues<ControlMode>().firstOrNull { it.name == controlMode } ?: ControlMode.BUTTONS
}

@Keep
@IgnoreExtraProperties
data class OwnedCar(
    val userId: String = "",
    val carId: String = "",
    val unlocked: Boolean = false,
    val topSpeedLvl: Long = 1L,
    val accelLvl: Long = 1L,
    val handlingLvl: Long = 1L,
    val nitroLvl: Long = 1L,
    val paintHex: String = "#E6EBF5",
    val finishType: String = FinishType.CLEARCOAT.name,
    val underglowHex: String = "#00E5FF",
    val underglowEnabled: Boolean = true,
    val rimStyle: String = RimStyle.FORGED_SPLIT.name,
    val caliperHex: String = "#FF6D00",
    val gtWingEnabled: Boolean = true,
    val widebodyEnabled: Boolean = false,
    val exhaustTone: String = ExhaustTone.V8_MUSCLE.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedFinishType(): FinishType =
        enumValues<FinishType>().firstOrNull { it.name == finishType } ?: FinishType.CLEARCOAT

    fun parsedRimStyle(): RimStyle =
        enumValues<RimStyle>().firstOrNull { it.name == rimStyle } ?: RimStyle.FORGED_SPLIT

    fun parsedExhaustTone(): ExhaustTone =
        enumValues<ExhaustTone>().firstOrNull { it.name == exhaustTone } ?: ExhaustTone.V8_MUSCLE

    fun totalRatingBonus(): Int =
        ((topSpeedLvl - 1) * 18 + (accelLvl - 1) * 15 + (handlingLvl - 1) * 14 + (nitroLvl - 1) * 16).toInt()
}

@Keep
@IgnoreExtraProperties
data class RaceRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val trackId: String = "tokyo_rain",
    val eventMode: String = EventMode.CLASSIC.name,
    val carId: String = "bmw_m3_gtr",
    val position: Long = 1L,
    val timeMs: Long = 60000L,
    val topSpeedKmh: Long = 350L,
    val takedowns: Long = 0L,
    val driftMeters: Long = 0L,
    val airTimeMs: Long = 0L,
    val coinsEarned: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiTuningNote(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = "TUNING",
    val title: String = "",
    val body: String = "",
    val carId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
