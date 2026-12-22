package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.models.HypercarSpec
import com.example.data.models.OwnedCar
import com.example.engine.NitroState
import com.example.engine.drawHypercarRearView
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.parseHexColorSafe
import kotlin.math.sin

enum class GarageFocus(val label: String, val zoom: Float, val panY: Float) {
    OVERVIEW("شامل", 1.0f, 0f),
    ENGINE("المحرك", 1.24f, 0.14f),
    WHEELS("الجنوط والمكابح", 1.32f, -0.06f),
    EXHAUST("العادم واللهب", 1.38f, -0.14f)
}

/**
 * Interactive 3D-feel Automotive Studio Garage with reflective floor,
 * horizontal drag turntable yaw, cinematic camera zoom on upgrade focus,
 * and live test exhaust backfire flames.
 */
@Composable
fun GarageStudioView(
    spec: HypercarSpec,
    ownedCar: OwnedCar?,
    focus: GarageFocus,
    exhaustTestFlash: Float,
    modifier: Modifier = Modifier
) {
    var yaw by remember { mutableFloatStateOf(0.18f) }
    val animZoom by animateFloatAsState(
        targetValue = focus.zoom,
        animationSpec = spring(stiffness = 120f, dampingRatio = 0.78f),
        label = "garage_zoom"
    )
    val animPanY by animateFloatAsState(
        targetValue = focus.panY,
        animationSpec = spring(stiffness = 120f, dampingRatio = 0.78f),
        label = "garage_pan"
    )
    val infinite = rememberInfiniteTransition(label = "studio_sweep")
    val lightSweep by infinite.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Reverse),
        label = "sweep"
    )

    val classColor = parseHexColorSafe(spec.carClass.badgeHex)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(250.dp)
            .clip(RoundedCornerShape(22.dp))
            .border(1.dp, NeonCyan.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
            .pointerInput(Unit) {
                detectHorizontalDragGestures { _, dragAmount ->
                    yaw = (yaw + dragAmount * 0.008f).coerceIn(-0.9f, 0.9f)
                }
            }
    ) {
        // Photorealistic Luxury Studio Garage Backdrop
        Image(
            painter = painterResource(id = R.drawable.img_garage_studio),
            contentDescription = "استوديو الجراج",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Subtle atmospheric gradient for depth & crisp car contrast
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0x33050811), Color.Transparent, Color(0xCC060912))
                    )
                )
        )

        // Hypercar + Floor Mirror Reflection Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f
            val cy = h * (0.64f + animPanY)
            val carWidth = (w * 0.62f * animZoom).coerceAtMost(w * 0.92f)

            // Glossy Epoxy Floor Mirror Reflection (inverted car subtle alpha)
            scale(scaleX = 1f, scaleY = -0.35f, pivot = Offset(cx, cy + carWidth * 0.21f)) {
                drawHypercarRearView(
                    center = Offset(cx, cy + carWidth * 0.08f),
                    widthPx = carWidth,
                    spec = spec,
                    ownedCar = ownedCar,
                    spoilerLift = 0.45f,
                    highlightSweep = lightSweep,
                    alphaOverride = 0.22f,
                    yawAngle = yaw
                )
            }

            // Primary Hero Hypercar Render
            drawHypercarRearView(
                center = Offset(cx, cy),
                widthPx = carWidth,
                spec = spec,
                ownedCar = ownedCar,
                brakeGlow = if (focus == GarageFocus.WHEELS) 0.78f else 0.15f,
                nitroState = if (exhaustTestFlash > 0.2f) NitroState.AMBER else NitroState.NONE,
                backfireFlash = exhaustTestFlash,
                spoilerLift = if (focus == GarageFocus.EXHAUST) 0.92f else 0.35f,
                highlightSweep = lightSweep + sin(yaw),
                yawAngle = yaw
            )
        }

        // Top Class Badge + Car Manufacturer Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = spec.manufacturer,
                    fontFamily = OrbitronFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = NeonCyan
                )
                Text(
                    text = spec.name,
                    fontFamily = OrbitronFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp,
                    color = Color.White
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(classColor.copy(alpha = 0.22f))
                    .border(1.5.dp, classColor, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "فئة ${spec.carClass.label}",
                    fontFamily = CairoFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp,
                    color = classColor
                )
            }
        }

        // Bottom Hint & Camera Focus Label
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "اسحب أفقياً لتدوير السيارة 360°",
                fontFamily = CairoFontFamily,
                fontSize = 11.sp,
                color = Color(0xFFB8C7E0)
            )
            Text(
                text = "زاوية الكاميرا: ${focus.label}",
                fontFamily = CairoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = NeonCyan
            )
        }
    }
}
