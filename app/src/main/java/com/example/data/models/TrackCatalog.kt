package com.example.data.models

import androidx.annotation.DrawableRes
import com.example.R

enum class WeatherType(val arabicLabel: String, val gripMultiplier: Float) {
    RAIN_NEON("ممطر ليلي (أسفلت عاكس)", 0.86f),
    SAND_SUNSET("غروب صحراوي ذهبي", 0.94f),
    SNOW_ICE("ثلوج وجليد لامع", 0.76f),
    NIGHT_CLEAR("ليل صافي + كشافات", 0.98f)
}

data class TrackSpec(
    val id: String,
    val arabicName: String,
    val regionLabel: String,
    val lengthMeters: Float,
    val totalLaps: Int,
    val weather: WeatherType,
    @DrawableRes val backdropRes: Int,
    val skyTopHex: Long,
    val skyBottomHex: Long,
    val roadDarkHex: Long,
    val roadLightHex: Long,
    val shoulderPrimaryHex: Long,
    val shoulderSecondaryHex: Long,
    val guardrailGlowHex: Long,
    val ambientTintHex: Long,
    val hasTunnels: Boolean = false,
    val hasFireworks: Boolean = true,
    val hasBalloons: Boolean = false,
    val hasStuntRamps: Boolean = true
)

object TrackCatalog {
    val allTracks: List<TrackSpec> = listOf(
        TrackSpec(
            id = "tokyo_rain",
            arabicName = "طوكيو الليلي الممطر",
            regionLabel = "شينجوكو السريع • نيون وانعكاسات",
            lengthMeters = 4200f,
            totalLaps = 2,
            weather = WeatherType.RAIN_NEON,
            backdropRes = R.drawable.img_hero_tokyo,
            skyTopHex = 0xFF060A18,
            skyBottomHex = 0xFF1A1F4A,
            roadDarkHex = 0xFF101522,
            roadLightHex = 0xFF172034,
            shoulderPrimaryHex = 0xFF00E5FF,
            shoulderSecondaryHex = 0xFFFF1744,
            guardrailGlowHex = 0xFF00E5FF,
            ambientTintHex = 0xFF00E5FF,
            hasTunnels = true,
            hasFireworks = false,
            hasBalloons = false,
            hasStuntRamps = true
        ),
        TrackSpec(
            id = "dubai_sunset",
            arabicName = "دبي — الغروب الذهبي",
            regionLabel = "ناطحات السحاب • عاصفة رملية",
            lengthMeters = 4600f,
            totalLaps = 2,
            weather = WeatherType.SAND_SUNSET,
            backdropRes = R.drawable.img_track_dubai,
            skyTopHex = 0xFF2B1328,
            skyBottomHex = 0xFFEB7D2A,
            roadDarkHex = 0xFF1B191E,
            roadLightHex = 0xFF252229,
            shoulderPrimaryHex = 0xFFFF9100,
            shoulderSecondaryHex = 0xFF1F1612,
            guardrailGlowHex = 0xFFFFB300,
            ambientTintHex = 0xFFFF9100,
            hasTunnels = false,
            hasFireworks = true,
            hasBalloons = false,
            hasStuntRamps = true
        ),
        TrackSpec(
            id = "alps_ice",
            arabicName = "جبال الألب — آيسلندا",
            regionLabel = "أنفاق صخرية • جليد وتساقط ثلج",
            lengthMeters = 4400f,
            totalLaps = 2,
            weather = WeatherType.SNOW_ICE,
            backdropRes = R.drawable.img_track_alps,
            skyTopHex = 0xFF0C182C,
            skyBottomHex = 0xFF425C7E,
            roadDarkHex = 0xFF1C2636,
            roadLightHex = 0xFF28354A,
            shoulderPrimaryHex = 0xFFE3F2FD,
            shoulderSecondaryHex = 0xFF00B0FF,
            guardrailGlowHex = 0xFF40C4FF,
            ambientTintHex = 0xFF80D8FF,
            hasTunnels = true,
            hasFireworks = true,
            hasBalloons = true,
            hasStuntRamps = true
        ),
        TrackSpec(
            id = "harbor_stunt",
            arabicName = "الميناء والمطار السري",
            regionLabel = "منحدرات Barrel Roll • ممرات مختصرة",
            lengthMeters = 4800f,
            totalLaps = 2,
            weather = WeatherType.NIGHT_CLEAR,
            backdropRes = R.drawable.img_garage_studio,
            skyTopHex = 0xFF050811,
            skyBottomHex = 0xFF142138,
            roadDarkHex = 0xFF141821,
            roadLightHex = 0xFF1E2533,
            shoulderPrimaryHex = 0xFFFFEA00,
            shoulderSecondaryHex = 0xFF161B26,
            guardrailGlowHex = 0xFFFF7A00,
            ambientTintHex = 0xFFE040FB,
            hasTunnels = true,
            hasFireworks = true,
            hasBalloons = true,
            hasStuntRamps = true
        )
    )

    fun byId(id: String): TrackSpec = allTracks.firstOrNull { it.id == id } ?: allTracks.first()
}
