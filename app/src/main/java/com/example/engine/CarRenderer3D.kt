package com.example.engine

import android.graphics.Color as AndroidColor
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.data.models.BodySilhouette
import com.example.data.models.FinishType
import com.example.data.models.HypercarSpec
import com.example.data.models.OwnedCar
import com.example.data.models.RimStyle
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

fun parseColorSafe(hex: String, fallback: Color = Color(0xFF00E5FF)): Color =
    try {
        Color(AndroidColor.parseColor(hex))
    } catch (_: Exception) {
        fallback
    }

private fun Color.lighten(factor: Float): Color = Color(
    red = (red + (1f - red) * factor).coerceIn(0f, 1f),
    green = (green + (1f - green) * factor).coerceIn(0f, 1f),
    blue = (blue + (1f - blue) * factor).coerceIn(0f, 1f),
    alpha = alpha
)

private fun Color.darken(factor: Float): Color = Color(
    red = (red * (1f - factor)).coerceIn(0f, 1f),
    green = (green * (1f - factor)).coerceIn(0f, 1f),
    blue = (blue * (1f - factor)).coerceIn(0f, 1f),
    alpha = alpha
)

/**
 * Renders an authentic aerodynamic hypercar silhouette with clearcoat/carbon/matte shading,
 * active aero spoiler, spinning alloy rims, glowing Brembo brakes, exhaust flames, underglow,
 * volumetric headlights, and optional Shockwave/EMP energy aura.
 */
fun DrawScope.drawHypercarRearView(
    center: Offset,
    widthPx: Float,
    spec: HypercarSpec,
    ownedCar: OwnedCar?,
    steerRoll: Float = 0f,
    pitchOffset: Float = 0f,
    wheelRot: Float = 0f,
    brakeGlow: Float = 0f,
    nitroState: NitroState = NitroState.NONE,
    backfireFlash: Float = 0f,
    spoilerLift: Float = 0.25f,
    isPolice: Boolean = false,
    isGhost: Boolean = false,
    infectedActive: Boolean = false,
    shieldActive: Boolean = false,
    policeFlashPhase: Float = 0f,
    barrelRollDeg: Float = 0f,
    flatSpinDeg: Float = 0f,
    highlightSweep: Float = 0f,
    alphaOverride: Float = 1f,
    yawAngle: Float = 0f // Used in Garage turntable
) {
    val paintHex = ownedCar?.paintHex ?: spec.defaultPaintHex
    val baseColor = if (isPolice) Color(0xFF0E1420) else parseColorSafe(paintHex, Color(0xFF2196F3))
    val accentColor = parseColorSafe(spec.accentHex, Color(0xFF00E5FF))
    val finishType = ownedCar?.parsedFinishType() ?: FinishType.CLEARCOAT
    val underglowOn = (ownedCar?.underglowEnabled ?: true) && !isGhost
    val underglowColor = when {
        infectedActive -> Color(0xFF76FF03)
        nitroState == NitroState.SHOCKWAVE -> Color(0xFFE040FB)
        else -> parseColorSafe(ownedCar?.underglowHex ?: "#00E5FF", Color(0xFF00E5FF))
    }
    val caliperColor = parseColorSafe(ownedCar?.caliperHex ?: spec.defaultCaliperHex, Color(0xFFFF6D00))
    val widebody = ownedCar?.widebodyEnabled ?: spec.defaultWidebody
    val gtWing = ownedCar?.gtWingEnabled ?: spec.defaultGtWing
    val rimStyle = ownedCar?.parsedRimStyle() ?: RimStyle.FORGED_SPLIT

    val h = widthPx * 0.44f
    val bodyW = widthPx * (if (widebody) 1.08f else 1.0f)
    val yawScaleX = (1f - abs(sin(yawAngle)) * 0.12f)
    val yawShiftX = sin(yawAngle) * widthPx * 0.12f
    val alpha = if (isGhost) 0.42f else alphaOverride

    withTransform({
        translate(center.x, center.y - pitchOffset * h * 0.08f)
        rotate(degrees = steerRoll * 5.2f + barrelRollDeg, pivot = Offset.Zero)
        scale(
            scaleX = yawScaleX * (if (flatSpinDeg != 0f) cos(flatSpinDeg * PI.toFloat() / 180f).coerceIn(0.25f, 1f).let { if (it < 0) -it else it } else 1f),
            scaleY = 1f,
            pivot = Offset.Zero
        )
    }) {
        // Ground contact shadow + ambient occlusion
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color.Black.copy(alpha = 0.85f * alpha), Color.Transparent),
                center = Offset(0f, h * 0.48f),
                radius = bodyW * 0.65f
            ),
            topLeft = Offset(-bodyW * 0.62f, h * 0.25f),
            size = Size(bodyW * 1.24f, h * 0.42f)
        )

        // Underglow Neon ground bounce
        if (underglowOn) {
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        underglowColor.copy(alpha = 0.55f * alpha),
                        underglowColor.copy(alpha = 0.16f * alpha),
                        Color.Transparent
                    ),
                    center = Offset(0f, h * 0.47f),
                    radius = bodyW * 0.60f
                ),
                topLeft = Offset(-bodyW * 0.58f, h * 0.29f),
                size = Size(bodyW * 1.16f, h * 0.34f)
            )
        }

        // Shockwave / EMP plasma aura
        if (nitroState == NitroState.SHOCKWAVE || shieldActive || infectedActive) {
            val auraColor = when {
                shieldActive -> Color(0xFF00E5FF)
                infectedActive -> Color(0xFF76FF03)
                else -> Color(0xFFE040FB)
            }
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        auraColor.copy(alpha = 0.35f * alpha),
                        auraColor.copy(alpha = 0.14f * alpha),
                        Color.Transparent
                    ),
                    center = Offset(0f, 0f),
                    radius = bodyW * 0.85f
                ),
                topLeft = Offset(-bodyW * 0.82f, -h * 0.95f),
                size = Size(bodyW * 1.64f, h * 1.75f)
            )
            drawOval(
                color = auraColor.copy(alpha = 0.72f * alpha),
                topLeft = Offset(-bodyW * 0.60f, -h * 0.56f),
                size = Size(bodyW * 1.20f, h * 1.16f),
                style = Stroke(width = (widthPx * 0.015f).coerceAtLeast(1.8f))
            )
        }

        // Rear Tires + Multi-spoke Alloy Rims + Glowing Brembo Brakes
        val tireW = bodyW * 0.175f
        val tireH = h * 0.48f
        val leftTireX = -bodyW * 0.475f + yawShiftX * 0.3f
        val rightTireX = bodyW * 0.475f - tireW + yawShiftX * 0.3f
        val tireY = h * 0.04f

        listOf(leftTireX to true, rightTireX to false).forEach { (tx, isLeft) ->
            // Tire rubber sidewall with curvature
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF141820), Color(0xFF090B0F), Color(0xFF1C222D))
                ),
                topLeft = Offset(tx, tireY),
                size = Size(tireW, tireH),
                cornerRadius = CornerRadius(tireW * 0.28f, tireW * 0.28f),
                alpha = alpha
            )
            // Tread micro-grooves
            val grooveOffset = ((wheelRot * 14f) % (tireH * 0.25f))
            for (g in 0..3) {
                val gy = tireY + ((g * tireH * 0.25f + grooveOffset) % tireH)
                drawLine(
                    color = Color(0xFF283040).copy(alpha = 0.55f * alpha),
                    start = Offset(tx + tireW * 0.15f, gy),
                    end = Offset(tx + tireW * 0.85f, gy),
                    strokeWidth = 1.4f
                )
            }
            // Inner glowing brake disc & caliper visible on deep angle/widebody
            val discCenter = Offset(if (isLeft) tx + tireW * 0.84f else tx + tireW * 0.16f, tireY + tireH * 0.5f)
            if (brakeGlow > 0.08f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFF6D00).copy(alpha = brakeGlow * 0.9f * alpha),
                            Color(0xFFFF1744).copy(alpha = brakeGlow * 0.45f * alpha),
                            Color.Transparent
                        ),
                        center = discCenter,
                        radius = tireW * 0.52f
                    ),
                    radius = tireW * 0.52f,
                    center = discCenter
                )
            }
            drawCircle(
                color = caliperColor.copy(alpha = 0.95f * alpha),
                radius = tireW * 0.14f,
                center = Offset(discCenter.x, discCenter.y - tireH * 0.1f)
            )
        }

        // Main Wide Lower Body Sculpt (Aerodynamic Rear Haunches)
        val haunchPath = Path().apply {
            moveTo(-bodyW * 0.48f, h * 0.26f)
            cubicTo(
                -bodyW * 0.51f, -h * 0.04f,
                -bodyW * 0.42f, -h * 0.22f,
                -bodyW * 0.30f, -h * 0.27f
            )
            lineTo(bodyW * 0.30f, -h * 0.27f)
            cubicTo(
                bodyW * 0.42f, -h * 0.22f,
                bodyW * 0.51f, -h * 0.04f,
                bodyW * 0.48f, h * 0.26f
            )
            quadraticTo(bodyW * 0.42f, h * 0.38f, bodyW * 0.26f, h * 0.39f)
            lineTo(-bodyW * 0.26f, h * 0.39f)
            quadraticTo(-bodyW * 0.42f, h * 0.38f, -bodyW * 0.48f, h * 0.26f)
            close()
        }

        val bodyBrush = when (finishType) {
            FinishType.CLEARCOAT -> Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to baseColor.lighten(0.42f).copy(alpha = alpha),
                    0.28f to baseColor.copy(alpha = alpha),
                    0.62f to baseColor.darken(0.28f).copy(alpha = alpha),
                    1.0f to Color(0xFF0A0E17).copy(alpha = alpha)
                ),
                startY = -h * 0.3f,
                endY = h * 0.42f
            )
            FinishType.CARBON -> Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF28303D).copy(alpha = alpha),
                    Color(0xFF141820).copy(alpha = alpha),
                    Color(0xFF0B0E14).copy(alpha = alpha)
                ),
                startY = -h * 0.3f,
                endY = h * 0.42f
            )
            FinishType.MATTE -> Brush.verticalGradient(
                colors = listOf(
                    baseColor.lighten(0.10f).copy(alpha = alpha),
                    baseColor.darken(0.22f).copy(alpha = alpha),
                    baseColor.darken(0.42f).copy(alpha = alpha)
                ),
                startY = -h * 0.3f,
                endY = h * 0.42f
            )
        }
        drawPath(haunchPath, brush = bodyBrush)

        // Carbon fiber weave lines when CARBON finish is active
        if (finishType == FinishType.CARBON) {
            val step = (widthPx * 0.04f).coerceAtLeast(3f)
            var cx = -bodyW * 0.44f
            while (cx < bodyW * 0.44f) {
                drawLine(
                    color = Color(0xFF475569).copy(alpha = 0.28f * alpha),
                    start = Offset(cx, -h * 0.22f),
                    end = Offset(cx + h * 0.25f, h * 0.25f),
                    strokeWidth = 1f
                )
                cx += step
            }
        }

        // BMW M3 GTR / Street Livery Racing Stripes
        if (spec.silhouette == BodySilhouette.BMW_M3_GTR || spec.silhouette == BodySilhouette.MUSTANG_GT500) {
            val stripePath = Path().apply {
                moveTo(-bodyW * 0.14f, -h * 0.27f)
                lineTo(bodyW * 0.14f, -h * 0.27f)
                lineTo(bodyW * 0.18f, h * 0.28f)
                lineTo(-bodyW * 0.18f, h * 0.28f)
                close()
            }
            drawPath(stripePath, color = accentColor.copy(alpha = 0.85f * alpha))
        }

        // Cabin Greenhouse / Rear Fastback Glass
        val cabinW = when (spec.silhouette) {
            BodySilhouette.ASTON_VALKYRIE, BodySilhouette.BUGATTI_BOLIDE -> 0.50f
            BodySilhouette.DODGE_HELLCAT, BodySilhouette.BMW_M3_GTR, BodySilhouette.BMW_M4_COMP -> 0.62f
            else -> 0.56f
        }
        val cabinPath = Path().apply {
            moveTo(-bodyW * cabinW * 0.5f, -h * 0.24f)
            cubicTo(
                -bodyW * cabinW * 0.44f, -h * 0.52f,
                -bodyW * cabinW * 0.28f, -h * 0.58f,
                0f, -h * 0.58f
            )
            cubicTo(
                bodyW * cabinW * 0.28f, -h * 0.58f,
                bodyW * cabinW * 0.44f, -h * 0.52f,
                bodyW * cabinW * 0.5f, -h * 0.24f
            )
            close()
        }
        drawPath(
            cabinPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF394E6B).copy(alpha = 0.92f * alpha),
                    Color(0xFF0A101D).copy(alpha = 0.98f * alpha)
                )
            )
        )

        // Rear Windshield Specular Sky Reflection
        val glassHighlight = Path().apply {
            moveTo(-bodyW * cabinW * 0.34f + highlightSweep * 8f, -h * 0.48f)
            lineTo(-bodyW * cabinW * 0.10f + highlightSweep * 8f, -h * 0.52f)
            lineTo(-bodyW * cabinW * 0.02f + highlightSweep * 8f, -h * 0.28f)
            lineTo(-bodyW * cabinW * 0.24f + highlightSweep * 8f, -h * 0.28f)
            close()
        }
        drawPath(glassHighlight, color = Color.White.copy(alpha = (if (finishType == FinishType.CLEARCOAT) 0.32f else 0.12f) * alpha))

        // Side aerodynamic mirrors
        drawRoundRect(
            color = baseColor.darken(0.15f).copy(alpha = alpha),
            topLeft = Offset(-bodyW * 0.39f, -h * 0.32f),
            size = Size(bodyW * 0.09f, h * 0.09f),
            cornerRadius = CornerRadius(4f, 4f)
        )
        drawRoundRect(
            color = baseColor.darken(0.15f).copy(alpha = alpha),
            topLeft = Offset(bodyW * 0.30f, -h * 0.32f),
            size = Size(bodyW * 0.09f, h * 0.09f),
            cornerRadius = CornerRadius(4f, 4f)
        )

        // Police Lightbar on Roof
        if (isPolice) {
            val leftOn = sin(policeFlashPhase * 12f) > 0f
            drawRoundRect(
                color = Color(0xFF101522),
                topLeft = Offset(-bodyW * 0.18f, -h * 0.67f),
                size = Size(bodyW * 0.36f, h * 0.10f),
                cornerRadius = CornerRadius(4f, 4f)
            )
            drawCircle(
                color = if (leftOn) Color(0xFFFF1744) else Color(0xFF4A0A16),
                radius = h * 0.075f,
                center = Offset(-bodyW * 0.11f, -h * 0.62f)
            )
            drawCircle(
                color = if (!leftOn) Color(0xFF2979FF) else Color(0xFF0A1D4A),
                radius = h * 0.075f,
                center = Offset(bodyW * 0.11f, -h * 0.62f)
            )
            // Police glow halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        (if (leftOn) Color(0xFFFF1744) else Color(0xFF2979FF)).copy(alpha = 0.55f),
                        Color.Transparent
                    ),
                    center = Offset(if (leftOn) -bodyW * 0.11f else bodyW * 0.11f, -h * 0.62f),
                    radius = bodyW * 0.32f
                ),
                radius = bodyW * 0.32f,
                center = Offset(if (leftOn) -bodyW * 0.11f else bodyW * 0.11f, -h * 0.62f)
            )
        }

        // Rear Carbon Diffuser + Vertical Aero Fins
        drawRoundRect(
            color = Color(0xFF0B0E16).copy(alpha = alpha),
            topLeft = Offset(-bodyW * 0.34f, h * 0.19f),
            size = Size(bodyW * 0.68f, h * 0.21f),
            cornerRadius = CornerRadius(6f, 6f)
        )
        for (f in -3..3) {
            val fx = f * bodyW * 0.082f
            drawLine(
                color = Color(0xFF2E384D).copy(alpha = alpha),
                start = Offset(fx, h * 0.20f),
                end = Offset(fx * 1.06f, h * 0.39f),
                strokeWidth = (widthPx * 0.01f).coerceAtLeast(1.5f)
            )
        }

        // Authentic Exhaust Tips (Quad / Center / Titanium)
        val exhaustPositions = when (spec.silhouette) {
            BodySilhouette.PAGANI_HUAYRA, BodySilhouette.BUGATTI_CHIRON, BodySilhouette.BUGATTI_BOLIDE ->
                listOf(-bodyW * 0.07f, 0f, bodyW * 0.07f)
            BodySilhouette.MCLAREN_765LT, BodySilhouette.KOENIGSEGG_JESKO, BodySilhouette.LAMBORGHINI_REVUELTO ->
                listOf(-bodyW * 0.10f, bodyW * 0.10f)
            else ->
                listOf(-bodyW * 0.24f, -bodyW * 0.17f, bodyW * 0.17f, bodyW * 0.24f)
        }
        val exY = when (spec.silhouette) {
            BodySilhouette.PAGANI_HUAYRA, BodySilhouette.LAMBORGHINI_REVUELTO -> h * 0.07f
            else -> h * 0.27f
        }
        exhaustPositions.forEach { ex ->
            drawCircle(
                color = Color(0xFF475569).copy(alpha = alpha),
                radius = widthPx * 0.024f,
                center = Offset(ex, exY)
            )
            drawCircle(
                color = Color(0xFF05070B).copy(alpha = alpha),
                radius = widthPx * 0.017f,
                center = Offset(ex, exY)
            )
            // Nitro Flame Cones OR Backfire Pops
            if (nitroState != NitroState.NONE || backfireFlash > 0.1f) {
                val flameCore = when {
                    nitroState == NitroState.SHOCKWAVE -> Color(0xFFE040FB)
                    nitroState == NitroState.PERFECT -> Color(0xFFFF1744)
                    nitroState == NitroState.AMBER -> Color(0xFFFFEA00)
                    nitroState == NitroState.BLUE -> Color(0xFF00E5FF)
                    else -> Color(0xFFFF9100)
                }
                val flameLen = h * (0.28f + (if (nitroState != NitroState.NONE) nitroState.stageInt * 0.12f else 0f) + backfireFlash * 0.35f)
                val fPath = Path().apply {
                    moveTo(ex - widthPx * 0.022f, exY)
                    lineTo(ex + widthPx * 0.022f, exY)
                    lineTo(ex, exY + flameLen)
                    close()
                }
                drawPath(
                    fPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.White, flameCore, flameCore.copy(alpha = 0f)),
                        startY = exY,
                        endY = exY + flameLen
                    )
                )
            }
        }

        // Signature LED Taillight Bars (Real-World Car Specific!)
        val tailAlpha = (0.72f + brakeGlow * 0.28f) * alpha
        val tailGlowRadius = widthPx * (0.12f + brakeGlow * 0.09f)
        when (spec.silhouette) {
            BodySilhouette.NISSAN_GTR_R35 -> {
                // Iconic Quad Round GT-R Halo Taillights
                listOf(-bodyW * 0.36f, -bodyW * 0.25f, bodyW * 0.25f, bodyW * 0.36f).forEach { lx ->
                    drawCircle(Color(0xFFFF1744).copy(alpha = tailAlpha * 0.38f), radius = tailGlowRadius * 0.65f, center = Offset(lx, -h * 0.02f))
                    drawCircle(Color(0xFFFF1744).copy(alpha = tailAlpha), radius = widthPx * 0.036f, center = Offset(lx, -h * 0.02f), style = Stroke(widthPx * 0.015f))
                }
            }
            BodySilhouette.LAMBORGHINI_REVUELTO -> {
                // Sharp Y-shaped LED Taillights
                listOf(-1f, 1f).forEach { side ->
                    val yCx = side * bodyW * 0.30f
                    drawLine(Color(0xFFFF3D00).copy(alpha = tailAlpha), Offset(yCx, -h * 0.04f), Offset(yCx + side * bodyW * 0.09f, -h * 0.12f), strokeWidth = (widthPx * 0.018f).coerceAtLeast(2f), cap = StrokeCap.Round)
                    drawLine(Color(0xFFFF3D00).copy(alpha = tailAlpha), Offset(yCx, -h * 0.04f), Offset(yCx + side * bodyW * 0.09f, h * 0.04f), strokeWidth = (widthPx * 0.018f).coerceAtLeast(2f), cap = StrokeCap.Round)
                    drawLine(Color(0xFFFFAB00).copy(alpha = tailAlpha), Offset(yCx, -h * 0.04f), Offset(yCx - side * bodyW * 0.11f, -h * 0.04f), strokeWidth = (widthPx * 0.014f).coerceAtLeast(1.8f), cap = StrokeCap.Round)
                }
            }
            BodySilhouette.BUGATTI_CHIRON, BodySilhouette.PORSCHE_GT3RS, BodySilhouette.ASTON_VALKYRIE -> {
                // Continuous razor-blade rear lightbar
                drawLine(
                    color = Color(0xFFFF1744).copy(alpha = 0.35f * tailAlpha),
                    start = Offset(-bodyW * 0.42f, -h * 0.02f),
                    end = Offset(bodyW * 0.42f, -h * 0.02f),
                    strokeWidth = (widthPx * 0.06f).coerceAtLeast(6f),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFFFF5252).copy(alpha = tailAlpha),
                    start = Offset(-bodyW * 0.41f, -h * 0.02f),
                    end = Offset(bodyW * 0.41f, -h * 0.02f),
                    strokeWidth = (widthPx * 0.018f).coerceAtLeast(2.2f),
                    cap = StrokeCap.Round
                )
            }
            else -> {
                // Aggressive twin LED strips (Ferrari/McLaren/BMW/Mustang)
                listOf(-1f, 1f).forEach { side ->
                    val startX = side * bodyW * 0.40f
                    val endX = side * bodyW * 0.18f
                    drawLine(
                        color = Color(0xFFFF1744).copy(alpha = 0.42f * tailAlpha),
                        start = Offset(startX, -h * 0.02f),
                        end = Offset(endX, -h * 0.01f),
                        strokeWidth = (widthPx * 0.055f).coerceAtLeast(5.5f),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = if (brakeGlow > 0.4f) Color(0xFFFF8A80) else Color(0xFFFF1744).copy(alpha = tailAlpha),
                        start = Offset(startX, -h * 0.02f),
                        end = Offset(endX, -h * 0.01f),
                        strokeWidth = (widthPx * 0.02f).coerceAtLeast(2.4f),
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        // License plate micro-badge
        drawRoundRect(
            color = Color(0xFF0A0F1A).copy(alpha = alpha),
            topLeft = Offset(-bodyW * 0.09f, h * 0.04f),
            size = Size(bodyW * 0.18f, h * 0.09f),
            cornerRadius = CornerRadius(3f, 3f)
        )
        drawRoundRect(
            color = accentColor.copy(alpha = 0.7f * alpha),
            topLeft = Offset(-bodyW * 0.09f, h * 0.04f),
            size = Size(bodyW * 0.18f, h * 0.09f),
            cornerRadius = CornerRadius(3f, 3f),
            style = Stroke(1.2f)
        )

        // Active Aero GT Wing Spoiler (lifts & tilts with speed/braking!)
        if (gtWing) {
            val liftY = -h * (0.31f + spoilerLift * 0.14f)
            // Swan-neck struts
            drawLine(Color(0xFF141923).copy(alpha = alpha), Offset(-bodyW * 0.22f, -h * 0.22f), Offset(-bodyW * 0.20f, liftY), strokeWidth = (widthPx * 0.02f).coerceAtLeast(2f))
            drawLine(Color(0xFF141923).copy(alpha = alpha), Offset(bodyW * 0.22f, -h * 0.22f), Offset(bodyW * 0.20f, liftY), strokeWidth = (widthPx * 0.02f).coerceAtLeast(2f))
            // Carbon Wing Blade
            val wingThick = h * (0.055f + spoilerLift * 0.03f)
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF334155).copy(alpha = alpha), Color(0xFF0B0F18).copy(alpha = alpha))
                ),
                topLeft = Offset(-bodyW * 0.45f, liftY - wingThick),
                size = Size(bodyW * 0.90f, wingThick),
                cornerRadius = CornerRadius(4f, 4f)
            )
            // Wing Endplates with accent trim
            drawRect(accentColor.copy(alpha = alpha), topLeft = Offset(-bodyW * 0.46f, liftY - wingThick * 1.4f), size = Size(bodyW * 0.026f, wingThick * 1.8f))
            drawRect(accentColor.copy(alpha = alpha), topLeft = Offset(bodyW * 0.434f, liftY - wingThick * 1.4f), size = Size(bodyW * 0.026f, wingThick * 1.8f))
        }

        // Dynamic Rim Preview Ring (subtle showcase detail in Garage zoom)
        if (rimStyle == RimStyle.TURBINE_AERO && yawAngle != 0f) {
            // Accent glow cue on outer fender edges
            drawLine(accentColor.copy(alpha = 0.55f * alpha), Offset(-bodyW * 0.48f, h * 0.1f), Offset(-bodyW * 0.48f, h * 0.26f), strokeWidth = 2.5f)
            drawLine(accentColor.copy(alpha = 0.55f * alpha), Offset(bodyW * 0.48f, h * 0.1f), Offset(bodyW * 0.48f, h * 0.26f), strokeWidth = 2.5f)
        }
    }
}

/**
 * First-person Cockpit View with carbon dash, rotating steering wheel, shift LEDs,
 * and rain/snow droplets across the windshield.
 */
fun DrawScope.drawCockpitOverlay(
    steerAngle: Float,
    rpmRatio: Float,
    speedKmh: Int,
    isRaining: Boolean,
    timeSec: Float
) {
    val w = size.width
    val h = size.height

    // Animated Rain Streaks on Windshield
    if (isRaining) {
        for (i in 0 until 22) {
            val rx = ((i * 97f + timeSec * 14f) % w)
            val ry = ((i * 151f + timeSec * 180f) % (h * 0.72f))
            drawLine(
                color = Color(0x88B3E5FC),
                start = Offset(rx, ry),
                end = Offset(rx + steerAngle * 18f, ry + 24f),
                strokeWidth = 2f,
                cap = StrokeCap.Round
            )
        }
    }

    // Carbon A-pillars framing the windshield
    val pillarLeft = Path().apply {
        moveTo(0f, 0f); lineTo(w * 0.08f, 0f); lineTo(w * 0.03f, h * 0.75f); lineTo(0f, h * 0.75f); close()
    }
    val pillarRight = Path().apply {
        moveTo(w, 0f); lineTo(w * 0.92f, 0f); lineTo(w * 0.97f, h * 0.75f); lineTo(w, h * 0.75f); close()
    }
    drawPath(pillarLeft, Color(0xFF0A0D14))
    drawPath(pillarRight, Color(0xFF0A0D14))

    // Dashboard cowl
    val dashPath = Path().apply {
        moveTo(0f, h)
        lineTo(0f, h * 0.78f)
        quadraticTo(w * 0.5f, h * 0.68f, w, h * 0.78f)
        lineTo(w, h)
        close()
    }
    drawPath(
        dashPath,
        brush = Brush.verticalGradient(colors = listOf(Color(0xFF1A2233), Color(0xFF070A12)), startY = h * 0.68f, endY = h)
    )

    // Rotating Alcantara + Carbon Steering Wheel
    val wheelCenter = Offset(w * 0.5f, h * 0.87f)
    val wheelR = minOf(w, h) * 0.24f
    rotate(degrees = steerAngle * 38f, pivot = wheelCenter) {
        drawCircle(
            color = Color(0xFF121826),
            radius = wheelR,
            center = wheelCenter,
            style = Stroke(width = wheelR * 0.14f)
        )
        drawCircle(
            color = Color(0xFF28344B),
            radius = wheelR * 1.01f,
            center = wheelCenter,
            style = Stroke(width = 2.5f)
        )
        // Racing 12-o'clock center stripe
        drawLine(
            color = Color(0xFFFF1744),
            start = Offset(wheelCenter.x, wheelCenter.y - wheelR * 1.07f),
            end = Offset(wheelCenter.x, wheelCenter.y - wheelR * 0.93f),
            strokeWidth = 8f
        )
        // Shift Light LEDs embedded in top rim
        for (i in -3..3) {
            val active = rpmRatio > (0.55f + (i + 3) * 0.06f)
            val ledColor = when {
                i < -1 -> Color(0xFF00E676)
                i < 2 -> Color(0xFFFFEA00)
                else -> Color(0xFFFF1744)
            }
            drawCircle(
                color = if (active) ledColor else Color(0xFF1E293B),
                radius = 5f,
                center = Offset(wheelCenter.x + i * 14f, wheelCenter.y - wheelR * 0.98f)
            )
        }
        // Spokes
        drawLine(Color(0xFF1E293B), wheelCenter, Offset(wheelCenter.x - wheelR * 0.92f, wheelCenter.y + wheelR * 0.12f), strokeWidth = 22f)
        drawLine(Color(0xFF1E293B), wheelCenter, Offset(wheelCenter.x + wheelR * 0.92f, wheelCenter.y + wheelR * 0.12f), strokeWidth = 22f)
        drawLine(Color(0xFF1E293B), wheelCenter, Offset(wheelCenter.x, wheelCenter.y + wheelR * 0.95f), strokeWidth = 26f)
        drawCircle(Color(0xFF0D131F), radius = wheelR * 0.30f, center = wheelCenter)
        drawCircle(
            color = if (speedKmh > 250) Color(0xFF00E5FF) else Color(0xFF334155),
            radius = wheelR * 0.24f,
            center = wheelCenter,
            style = Stroke(width = 2.5f)
        )
    }
}
