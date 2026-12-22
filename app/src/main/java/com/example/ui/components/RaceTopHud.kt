package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.LocalPolice
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.NitroState
import com.example.engine.RaceSnapshot
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.EmeraldGrip
import com.example.ui.theme.InfectedGreen
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NitroAmber
import com.example.ui.theme.NitroYellow
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.PoliceBlue
import com.example.ui.theme.RaceCrimson
import com.example.ui.theme.RajdhaniFontFamily
import com.example.ui.theme.ShockMagenta
import com.example.ui.theme.VictoryGold

private fun formatRaceTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    val hundredths = ((ms % 1000L) / 10L).coerceAtLeast(0L)
    return "%d:%02d.%02d".format(mins, secs, hundredths)
}

@Composable
fun RaceTopHud(
    snap: RaceSnapshot,
    onPause: () -> Unit,
    onReset: () -> Unit,
    onPhotoMode: () -> Unit,
    onCycleCamera: () -> Unit,
    onToggleFullscreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Start (RTL Right): Position, Millisecond Timer & Minimap
            Column(horizontalAlignment = Alignment.End) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xC8090F1E))
                        .border(1.dp, NeonCyan.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "المركز",
                        fontFamily = CairoFontFamily,
                        fontSize = 11.sp,
                        color = Color(0xFFB8C7E0)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "${snap.position}/${snap.totalRacers}",
                        fontFamily = OrbitronFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        color = if (snap.position == 1) VictoryGold else Color.White
                    )
                }
                Spacer(Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = formatRaceTime(snap.elapsedMs),
                        fontFamily = OrbitronFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = Color.White,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xB8080D1A))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                    Text(
                        text = "لفة ${snap.lap}/${snap.totalLaps}",
                        fontFamily = CairoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = NeonCyan
                    )
                }
                Spacer(Modifier.height(4.dp))
                // Compact translucent track minimap
                MiniMapBadge(progressPct = snap.progressPct)
            }

            // Center: Segmented Glowing Nitro Bar + Instant Action Popups (NFS No Limits style!)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xB80A0F1D))
                        .border(
                            1.2.dp,
                            when (snap.nitroState) {
                                NitroState.SHOCKWAVE -> ShockMagenta
                                NitroState.PERFECT -> RaceCrimson
                                else -> NeonCyan.copy(alpha = 0.5f)
                            },
                            RoundedCornerShape(12.dp)
                        )
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Bolt,
                        contentDescription = "نيترو",
                        tint = if (snap.infectedActive) InfectedGreen else if (snap.nitroPct >= 0.98f) ShockMagenta else NeonCyan,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    // 10 segmented glowing cells
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(2.5.dp)
                    ) {
                        val activeCells = (snap.nitroPct * 10f).toInt().coerceIn(0, 10)
                        for (i in 0 until 10) {
                            val lit = i < activeCells || snap.infectedActive
                            val cellColor = when {
                                snap.infectedActive -> InfectedGreen
                                snap.nitroState == NitroState.SHOCKWAVE -> ShockMagenta
                                snap.nitroState == NitroState.PERFECT -> RaceCrimson
                                snap.nitroState == NitroState.AMBER -> NitroYellow
                                i >= 8 -> ShockMagenta
                                i >= 5 -> NitroAmber
                                else -> NeonCyan
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(if (lit) cellColor else Color(0x33FFFFFF))
                            )
                        }
                    }
                }

                // Event status chips (Slipstream / Elimination / Infected)
                if (snap.slipstreaming || snap.infectedActive || snap.eliminationTimerSec < 19.8f && snap.eliminationTimerSec > 0f && snap.phase.name == "RACING") {
                    Spacer(Modifier.height(3.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (snap.slipstreaming) {
                            StatusPill("تيار هواء +سرعة", EmeraldGrip)
                        }
                        if (snap.infectedActive) {
                            StatusPill("عدوى ${snap.infectedTimerSec.toInt()}ث", InfectedGreen)
                        }
                    }
                }

                // Action Popups ("DRIFT +51", "TAKEDOWN!", "SHOCKWAVE!")
                Spacer(Modifier.height(4.dp))
                snap.popups.firstOrNull()?.let { popup ->
                    AnimatedVisibility(
                        visible = true,
                        enter = fadeIn() + slideInVertically { -it / 2 },
                        exit = fadeOut()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xC8070A12))
                                .border(1.dp, Color(popup.colorArgb), RoundedCornerShape(10.dp))
                                .padding(horizontal = 12.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = popup.text,
                                fontFamily = CairoFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp,
                                color = Color(popup.colorArgb)
                            )
                            Text(
                                text = popup.subText,
                                fontFamily = RajdhaniFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            // Top End (RTL Left): Pause + Progress % + Heat + Quick Utility Bar
            Column(horizontalAlignment = Alignment.Start) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = onPause,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xD82A144D))
                            .border(1.dp, ShockMagenta.copy(alpha = 0.7f), CircleShape)
                            .testTag("pause_race_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Pause,
                            contentDescription = "إيقاف مؤقت",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xC8090F1E))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "التقدم",
                            fontFamily = CairoFontFamily,
                            fontSize = 10.sp,
                            color = Color(0xFFB8C7E0)
                        )
                        Text(
                            text = "${snap.progressPct}%",
                            fontFamily = OrbitronFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            color = NeonCyan
                        )
                    }
                }

                // Quick utility buttons (48dp touch targets kept intact!)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onReset,
                        modifier = Modifier.testTag("reset_car_button")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = "إعادة تموضع", tint = NeonCyan, modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = onPhotoMode,
                        modifier = Modifier.testTag("photo_mode_button")
                    ) {
                        Icon(Icons.Filled.CameraAlt, contentDescription = "نمط التصوير", tint = VictoryGold, modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = onCycleCamera,
                        modifier = Modifier.testTag("camera_toggle_button")
                    ) {
                        Icon(Icons.Filled.Videocam, contentDescription = "تبديل الكاميرا", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = onToggleFullscreen,
                        modifier = Modifier.testTag("fullscreen_toggle_button")
                    ) {
                        Icon(Icons.Filled.Fullscreen, contentDescription = "ملء الشاشة", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }

                if (snap.heatLevel > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xD8151C36))
                            .border(1.dp, PoliceBlue, RoundedCornerShape(8.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Icon(Icons.Filled.LocalPolice, contentDescription = "شرطة", tint = RaceCrimson, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "خطورة ${snap.heatLevel}/5",
                            fontFamily = CairoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = Color.White
                        )
                    }
                }
            }
        }

        // Compact In-Race Challenge Indicator
        val activeChallenge = snap.challenges.firstOrNull { !it.completed } ?: snap.challenges.lastOrNull()
        if (activeChallenge != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0x990A0F1D))
                    .border(1.dp, if (activeChallenge.completed) VictoryGold else Color(0x33FFFFFF), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "تحدي",
                    tint = if (activeChallenge.completed) VictoryGold else Color(0xFF64748B),
                    modifier = Modifier.size(13.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "${activeChallenge.arabicTitle} (${activeChallenge.progress}/${activeChallenge.target})",
                    fontFamily = CairoFontFamily,
                    fontSize = 10.sp,
                    color = if (activeChallenge.completed) VictoryGold else Color(0xFFE2E8F0)
                )
            }
        }
    }
}

@Composable
private fun StatusPill(label: String, color: Color) {
    Text(
        text = label,
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp,
        color = color,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xCC0A101E))
            .border(1.dp, color.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
            .padding(horizontal = 7.dp, vertical = 2.dp)
    )
}

@Composable
private fun MiniMapBadge(progressPct: Int) {
    Canvas(
        modifier = Modifier
            .size(width = 72.dp, height = 36.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xAA080D18))
            .border(1.dp, Color(0x3300E5FF), RoundedCornerShape(8.dp))
            .padding(5.dp)
    ) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(6f, h - 6f)
            cubicTo(w * 0.25f, 4f, w * 0.55f, h - 4f, w - 6f, 6f)
        }
        drawPath(path, Color(0x55FFFFFF), style = Stroke(width = 3f, cap = StrokeCap.Round))
        val t = (progressPct / 100f).coerceIn(0f, 1f)
        val dotX = 6f + t * (w - 12f)
        val dotY = (h - 6f) - t * (h - 12f)
        drawCircle(
            brush = Brush.radialGradient(colors = listOf(NeonCyan, Color.Transparent), center = Offset(dotX, dotY), radius = 10f),
            radius = 10f,
            center = Offset(dotX, dotY)
        )
        drawCircle(Color.White, radius = 3.5f, center = Offset(dotX, dotY))
    }
}
