package com.example.ui.screens

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalPolice
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Token
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.EventMode
import com.example.data.models.HypercarCatalog
import com.example.data.models.OwnedCar
import com.example.data.models.PlayerProfile
import com.example.data.models.TrackCatalog
import com.example.data.models.TrackSpec
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.GlassCardBg
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NitroAmber
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.RaceCrimson
import com.example.ui.theme.ShockMagenta
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VictoryGold
import com.example.ui.theme.parseHexColorSafe
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeHubScreen(
    profile: PlayerProfile,
    ownedCars: Map<String, OwnedCar>,
    selectedTrackId: String,
    selectedEventMode: EventMode,
    radioTip: String?,
    onSelectTrack: (String) -> Unit,
    onSelectEvent: (EventMode) -> Unit,
    onStartRace: () -> Unit,
    onSpinWheel: () -> Unit,
    onRequestRadioTip: () -> Unit,
    onOpenGarage: () -> Unit
) {
    val activeSpec = HypercarCatalog.byId(profile.selectedCarId)
    val activeOwned = ownedCars[activeSpec.id]
    val activeTrack = TrackCatalog.byId(selectedTrackId)
    val animCoins by animateIntAsState(
        targetValue = profile.coins.toInt().coerceAtLeast(0),
        animationSpec = tween(600),
        label = "coins_counter"
    )
    val animTokens by animateIntAsState(
        targetValue = profile.tokens.toInt().coerceAtLeast(0),
        animationSpec = tween(600),
        label = "tokens_counter"
    )
    val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    val wheelAvailable = profile.lastWheelSpinDate != today

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Top Wallet & Level Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = profile.displayName,
                        fontFamily = CairoFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        color = Color.White
                    )
                    Text(
                        text = "المستوى ${profile.level} • انتصارات: ${profile.totalWins} • تحطيم: ${profile.totalTakedowns}",
                        fontFamily = CairoFontFamily,
                        fontSize = 11.sp,
                        color = TextSecondary
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CurrencyChip(
                        icon = Icons.Filled.MonetizationOn,
                        value = "%,d".format(animCoins),
                        accent = VictoryGold
                    )
                    CurrencyChip(
                        icon = Icons.Filled.Token,
                        value = animTokens.toString(),
                        accent = NeonCyan
                    )
                }
            }
        }

        // 2. Photorealistic Selected Track & Active Hypercar Hero Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(215.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.5.dp, NeonCyan.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
                    .clickable { onStartRace() }
                    .testTag("hero_race_card")
            ) {
                Image(
                    painter = painterResource(id = activeTrack.backdropRes),
                    contentDescription = activeTrack.arabicName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0x33070A12), Color(0x88070A12), Color(0xEE070A12))
                            )
                        )
                )

                // Track & Weather Badge
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xCC0A1020))
                            .border(1.dp, NeonCyan.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = activeTrack.weather.arabicLabel,
                            fontFamily = CairoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = NeonCyan
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(parseHexColorSafe(activeSpec.carClass.badgeHex).copy(alpha = 0.28f))
                            .border(1.dp, parseHexColorSafe(activeSpec.carClass.badgeHex), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "تقييم ${activeSpec.effectiveRating(activeOwned)}",
                            fontFamily = CairoFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp,
                            color = Color.White
                        )
                    }
                }

                // Bottom Car Title & Giant Start Race CTA
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeTrack.arabicName,
                            fontFamily = CairoFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 20.sp,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${activeSpec.name} • ${activeSpec.effectiveTopSpeed(activeOwned)} KM/H",
                            fontFamily = OrbitronFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = NeonCyan
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Button(
                        onClick = onStartRace,
                        colors = ButtonDefaults.buttonColors(containerColor = NitroAmber, contentColor = ObsidianBg),
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("start_race_button")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "انطلق للسباق",
                            fontFamily = CairoFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }

        // 3. Daily Wheel & Live AI Radio Tip Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (wheelAvailable) Brush.horizontalGradient(listOf(Color(0xFF3E194D), Color(0xFF1A2542)))
                            else Brush.horizontalGradient(listOf(GlassCardBg, GlassCardBg))
                        )
                        .border(1.dp, if (wheelAvailable) VictoryGold else Color(0x33FFFFFF), RoundedCornerShape(16.dp))
                        .clickable { onSpinWheel() }
                        .padding(12.dp)
                        .testTag("daily_wheel_button")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Casino, contentDescription = "عجلة الحظ", tint = VictoryGold, modifier = Modifier.size(26.dp))
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "عجلة الحظ اليومية",
                                fontFamily = CairoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = Color.White
                            )
                            Text(
                                text = if (wheelAvailable) "متاحة الآن! اجمع مكافأتك" else "تم السحب اليوم",
                                fontFamily = CairoFontFamily,
                                fontSize = 10.sp,
                                color = if (wheelAvailable) VictoryGold else TextSecondary
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(GlassCardBg)
                        .border(1.dp, NeonCyan.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                        .clickable { onRequestRadioTip() }
                        .padding(12.dp)
                        .testTag("radio_tip_button")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = "نصيحة المهندس", tint = NeonCyan, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "راديو المهندس",
                                fontFamily = CairoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = Color.White
                            )
                            Text(
                                text = "اطلب تكتيكاً سريعاً",
                                fontFamily = CairoFontFamily,
                                fontSize = 10.sp,
                                color = NeonCyan
                            )
                        }
                    }
                }
            }

            if (!radioTip.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xD80D1B2E))
                        .border(1.dp, NeonCyan.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    Text(
                        text = "🎙️ $radioTip",
                        fontFamily = CairoFontFamily,
                        fontSize = 12.sp,
                        color = Color.White
                    )
                }
            }
        }

        // 4. Track Selector (4 Photorealistic Environments)
        item {
            SectionHeader("المضامير الحية (4 بيئات واقعية)")
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(TrackCatalog.allTracks, key = { it.id }) { track ->
                    TrackCardItem(
                        track = track,
                        selected = track.id == selectedTrackId,
                        onClick = { onSelectTrack(track.id) }
                    )
                }
            }
        }

        // 5. Event Modes (Classic, Infected, Elimination, Gate Drift, Hot Pursuit, Time Attack, Grand Prix)
        item {
            SectionHeader("الفعاليات وأنماط الأكشن")
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(EventMode.entries, key = { it.name }) { mode ->
                    val isSel = mode == selectedEventMode
                    val accent = when (mode) {
                        EventMode.INFECTED -> Color(0xFF76FF03)
                        EventMode.HOT_PURSUIT -> Color(0xFF2979FF)
                        EventMode.ELIMINATION -> RaceCrimson
                        EventMode.GRAND_PRIX -> VictoryGold
                        EventMode.GATE_DRIFT -> NitroAmber
                        else -> NeonCyan
                    }
                    Column(
                        modifier = Modifier
                            .width(158.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isSel) accent.copy(alpha = 0.22f) else GlassCardBg)
                            .border(if (isSel) 1.8.dp else 1.dp, if (isSel) accent else Color(0x28FFFFFF), RoundedCornerShape(16.dp))
                            .clickable { onSelectEvent(mode) }
                            .padding(12.dp)
                            .testTag("event_${mode.name.lowercase()}")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Icon(
                                imageVector = when (mode) {
                                    EventMode.HOT_PURSUIT -> Icons.Filled.LocalPolice
                                    EventMode.GRAND_PRIX -> Icons.Filled.EmojiEvents
                                    else -> Icons.Filled.Speed
                                },
                                contentDescription = mode.arabicLabel,
                                tint = accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = mode.badge,
                                fontFamily = CairoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                                color = accent
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = mode.arabicLabel,
                            fontFamily = CairoFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            color = Color.White,
                            maxLines = 1
                        )
                        Text(
                            text = mode.description,
                            fontFamily = CairoFontFamily,
                            fontSize = 10.sp,
                            color = TextSecondary,
                            maxLines = 2
                        )
                    }
                }
            }
        }

        // 6. Quick Garage Teaser
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF141E36), Color(0xFF21163A))))
                    .border(1.dp, ShockMagenta.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                    .clickable { onOpenGarage() }
                    .padding(14.dp)
                    .testTag("open_garage_teaser"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "مرآبك يحتوي على ${ownedCars.size} / ${HypercarCatalog.allCars.size} سيارات خارقة",
                        fontFamily = CairoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color.White
                    )
                    Text(
                        text = "طوّر المحرك والجنوط واختبر صوت العادم الآن",
                        fontFamily = CairoFontFamily,
                        fontSize = 11.sp,
                        color = TextSecondary
                    )
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(ShockMagenta.copy(alpha = 0.25f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("→", color = ShockMagenta, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun TrackCardItem(track: TrackSpec, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .width(190.dp)
            .height(112.dp)
            .clip(RoundedCornerShape(18.dp))
            .border(if (selected) 2.dp else 1.dp, if (selected) NeonCyan else Color(0x33FFFFFF), RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .testTag("track_${track.id}")
    ) {
        Image(
            painter = painterResource(id = track.backdropRes),
            contentDescription = track.arabicName,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xDD060912))))
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp)
        ) {
            Text(
                text = track.arabicName,
                fontFamily = CairoFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.sp,
                color = if (selected) NeonCyan else Color.White,
                maxLines = 1
            )
            Text(
                text = track.regionLabel,
                fontFamily = CairoFontFamily,
                fontSize = 9.sp,
                color = TextSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
fun CurrencyChip(icon: androidx.compose.ui.graphics.vector.ImageVector, value: String, accent: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xD00D1426))
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
            .padding(horizontal = 9.dp, vertical = 5.dp)
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text(
            text = value,
            fontFamily = OrbitronFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = Color.White
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 16.sp,
        color = Color.White
    )
}
