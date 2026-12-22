package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.NitroState
import com.example.engine.RaceSnapshot
import com.example.ui.theme.EmeraldGrip
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NitroAmber
import com.example.ui.theme.NitroYellow
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.RaceCrimson
import com.example.ui.theme.RajdhaniFontFamily
import com.example.ui.theme.ShockMagenta
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Authentic Bugatti / Lamborghini / NFS No Limits glassmorphic dual analog+digital speedometer.
 * Includes live DRIFT distance badge, Shift Light bar, RPM x1000 dial (0-10), trembling redline needle,
 * giant digital KM/H readout, Gear indicator, and integrated 3-stage Nitro/Shockwave outer arc.
 */
@Composable
fun SupercarSpeedometerHud(
    snap: RaceSnapshot,
    modifier: Modifier = Modifier
) {
    val needleTarget = snap.rpmRatio.coerceIn(0f, 1f)
    val smoothRpm by animateFloatAsState(
        targetValue = needleTarget,
        animationSpec = spring(stiffness = 220f, dampingRatio = 0.72f),
        label = "rpm_needle"
    )
    val tremble = if (snap.rpmRatio > 0.88f) (Random.nextFloat() - 0.5f) * 3.5f else 0f

    val nitroColor = when (snap.nitroState) {
        NitroState.SHOCKWAVE -> ShockMagenta
        NitroState.PERFECT -> RaceCrimson
        NitroState.AMBER -> NitroYellow
        NitroState.BLUE -> NeonCyan
        NitroState.NONE -> if (snap.nitroPct >= 0.98f) ShockMagenta else NeonCyan.copy(alpha = 0.75f)
    }

    val speedGlowColor = when (snap.nitroState) {
        NitroState.SHOCKWAVE -> ShockMagenta
        NitroState.PERFECT -> RaceCrimson
        NitroState.AMBER -> NitroYellow
        NitroState.BLUE -> NeonCyan
        NitroState.NONE -> Color.White
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Live DRIFT meter directly above the speedometer (NFS No Limits style!)
        AnimatedVisibility(
            visible = snap.drifting && snap.currentDriftMeters > 2,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut() + scaleOut()
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xCC0D1322))
                    .border(1.5.dp, NitroAmber, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "DRIFT",
                    fontFamily = RajdhaniFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = NitroAmber
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "${snap.currentDriftMeters}m",
                    fontFamily = OrbitronFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    color = Color.White
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        // Shift Light Bar (Green -> Yellow -> Flashing Red)
        Row(
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xB0070B14))
                .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            for (i in 0 until 8) {
                val threshold = 0.45f + i * 0.068f
                val lit = snap.rpmRatio >= threshold
                val col = when {
                    i < 3 -> EmeraldGrip
                    i < 6 -> NitroYellow
                    else -> RaceCrimson
                }
                Box(
                    modifier = Modifier
                        .size(width = 11.dp, height = 5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (lit) col else Color(0xFF1F2A40))
                )
            }
        }

        Spacer(Modifier.height(3.dp))

        // Glassmorphic Circular Gauge
        Box(
            modifier = Modifier.size(144.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f
                val center = Offset(size.width / 2f, size.height / 2f)

                // Dark translucent glass backdrop
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xCC0D1426), Color(0xEE060A12)),
                        center = center,
                        radius = r
                    ),
                    radius = r - 2f,
                    center = center
                )
                drawCircle(
                    color = Color(0x44FFFFFF),
                    radius = r - 2f,
                    center = center,
                    style = Stroke(width = 1.6f)
                )

                // Outer integrated Nitro / Shockwave Arc
                val nitroArcInset = 5f
                drawArc(
                    color = Color(0x33FFFFFF),
                    startAngle = 140f,
                    sweepAngle = 260f,
                    useCenter = false,
                    topLeft = Offset(nitroArcInset, nitroArcInset),
                    size = Size(size.width - nitroArcInset * 2, size.height - nitroArcInset * 2),
                    style = Stroke(width = 5f, cap = StrokeCap.Round)
                )
                drawArc(
                    color = nitroColor,
                    startAngle = 140f,
                    sweepAngle = 260f * snap.nitroPct.coerceIn(0f, 1f),
                    useCenter = false,
                    topLeft = Offset(nitroArcInset, nitroArcInset),
                    size = Size(size.width - nitroArcInset * 2, size.height - nitroArcInset * 2),
                    style = Stroke(width = 5.5f, cap = StrokeCap.Round)
                )

                // Inner RPM progress arc (white -> cyan -> redline 8-10)
                val rpmInset = 15f
                drawArc(
                    color = Color(0x28FFFFFF),
                    startAngle = 140f,
                    sweepAngle = 260f,
                    useCenter = false,
                    topLeft = Offset(rpmInset, rpmInset),
                    size = Size(size.width - rpmInset * 2, size.height - rpmInset * 2),
                    style = Stroke(width = 6f, cap = StrokeCap.Butt)
                )
                // Redline zone (8-10)
                drawArc(
                    color = RaceCrimson.copy(alpha = 0.85f),
                    startAngle = 140f + 260f * 0.8f,
                    sweepAngle = 260f * 0.2f,
                    useCenter = false,
                    topLeft = Offset(rpmInset, rpmInset),
                    size = Size(size.width - rpmInset * 2, size.height - rpmInset * 2),
                    style = Stroke(width = 7f, cap = StrokeCap.Butt)
                )
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(Color.White, NeonCyan, RaceCrimson, Color.White)
                    ),
                    startAngle = 140f,
                    sweepAngle = 260f * smoothRpm,
                    useCenter = false,
                    topLeft = Offset(rpmInset, rpmInset),
                    size = Size(size.width - rpmInset * 2, size.height - rpmInset * 2),
                    style = Stroke(width = 6.5f, cap = StrokeCap.Round)
                )

                // Tick Marks 0..10 (RPM x1000)
                for (t in 0..10) {
                    val deg = 140f + (t / 10f) * 260f
                    val rad = deg * PI.toFloat() / 180f
                    val inner = r - 24f
                    val outer = r - 13f
                    drawLine(
                        color = if (t >= 8) RaceCrimson else Color.White.copy(alpha = 0.9f),
                        start = Offset(center.x + cos(rad) * inner, center.y + sin(rad) * inner),
                        end = Offset(center.x + cos(rad) * outer, center.y + sin(rad) * outer),
                        strokeWidth = if (t % 2 == 0) 2.6f else 1.5f,
                        cap = StrokeCap.Round
                    )
                }

                // Trembling RPM Needle
                val needleDeg = 140f + smoothRpm * 260f + tremble
                rotate(degrees = needleDeg, pivot = center) {
                    drawLine(
                        color = if (snap.rpmRatio > 0.82f) RaceCrimson else NeonCyan,
                        start = Offset(center.x + 12f, center.y),
                        end = Offset(center.x + r - 18f, center.y),
                        strokeWidth = 3.2f,
                        cap = StrokeCap.Round
                    )
                }
            }

            // Center Digital Readout (KM/H + Gear + RPM x1000 label)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "RPM ×1000",
                    fontFamily = RajdhaniFontFamily,
                    fontSize = 8.sp,
                    color = TextSecondary,
                    letterSpacing = 0.6.sp
                )
                Text(
                    text = snap.speedKmh.toString().padStart(3, '0'),
                    fontFamily = OrbitronFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 30.sp,
                    color = speedGlowColor
                )
                Text(
                    text = "KM/H",
                    fontFamily = RajdhaniFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = NeonCyan
                )
                Spacer(Modifier.height(2.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (snap.rpmRatio > 0.85f) RaceCrimson else Color(0xFF1A2540))
                        .border(1.dp, NeonCyan.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = "G${snap.gear}",
                        fontFamily = OrbitronFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = Color.White
                    )
                }
            }
        }
    }
}
