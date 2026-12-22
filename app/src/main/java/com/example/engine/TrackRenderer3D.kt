package com.example.engine

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import com.example.data.models.CameraMode
import com.example.data.models.HypercarSpec
import com.example.data.models.OwnedCar
import com.example.data.models.WeatherType
import com.example.ui.theme.OrbitronFontFamily
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

/**
 * Next-Gen Pseudo-3D Perspective Racing Renderer.
 * Composites photorealistic generated track backdrops with wet neon asphalt reflections,
 * dynamic Dutch-angle drift tilt, tunnel arches, festival lights, stunt ramps, police chase,
 * opponent position badges, permanent skidmarks, slipstream wind ribbons, and object-pooled particles.
 */
fun DrawScope.drawRacingScene(
    sim: RacingSimulation,
    backdrop: ImageBitmap?,
    cameraMode: CameraMode,
    textMeasurer: TextMeasurer,
    photoPanX: Float = 0f,
    photoZoom: Float = 1f,
    photoFilterTint: Color = Color.Transparent
) {
    val w = size.width
    val h = size.height
    val snap = sim.snapshot()
    val horizonY = h * 0.43f + (sim.segmentAt(sim.playerZ).hill * 24f)
    val shakeX = if (sim.screenShake > 0.01f) (Random.nextFloat() - 0.5f) * 18f * sim.screenShake else 0f
    val shakeY = if (sim.screenShake > 0.01f) (Random.nextFloat() - 0.5f) * 12f * sim.screenShake else 0f
    val dutchAngle = if (cameraMode == CameraMode.COCKPIT) snap.cameraDutchDeg * 0.4f else snap.cameraDutchDeg

    val track = sim.track
    val skyTop = Color(track.skyTopHex)
    val skyBottom = Color(track.skyBottomHex)
    val roadDark = Color(track.roadDarkHex)
    val roadLight = Color(track.roadLightHex)
    val shoulderA = Color(track.shoulderPrimaryHex)
    val shoulderB = Color(track.shoulderSecondaryHex)
    val guardGlow = Color(track.guardrailGlowHex)
    val ambientTint = Color(track.ambientTintHex)

    rotate(degrees = dutchAngle, pivot = Offset(w * 0.5f, h * 0.5f)) {
        // 1. Sky gradient + Photorealistic Parallax Backdrop above horizon
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(skyTop, skyBottom),
                startY = 0f,
                endY = horizonY + 40f
            ),
            topLeft = Offset(-w * 0.2f, -h * 0.2f),
            size = Size(w * 1.4f, h * 0.72f)
        )

        if (backdrop != null) {
            val curveShift = (sim.segmentAt(sim.playerZ).curve * -48f) + photoPanX * 60f
            val drawW = (w * 1.24f * photoZoom).toInt()
            val drawH = (horizonY * 1.38f * photoZoom).toInt().coerceAtLeast(10)
            val offsetX = ((w - drawW) / 2f + curveShift + shakeX * 0.4f).toInt()
            val offsetY = (horizonY - drawH * 0.86f + shakeY * 0.3f).toInt()
            drawImage(
                image = backdrop,
                dstOffset = IntOffset(offsetX, offsetY),
                dstSize = IntSize(drawW, drawH),
                alpha = 0.88f
            )
            // Seamless atmospheric mist blend right at the horizon
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, skyBottom.copy(alpha = 0.55f), Color(0xFF0A0F1A)),
                    startY = horizonY * 0.65f,
                    endY = horizonY + 18f
                ),
                topLeft = Offset(-w * 0.2f, horizonY * 0.65f),
                size = Size(w * 1.4f, horizonY * 0.45f)
            )
        }

        // Festival Spotlights sweeping the sky (Forza Horizon atmosphere)
        for (s in -1..1) {
            val sweep = sin(sim.elapsedSec * (0.7f + abs(s) * 0.25f) + s * 2f) * w * 0.24f
            val baseX = w * 0.5f + s * w * 0.32f
            val beamPath = Path().apply {
                moveTo(baseX - 8f, horizonY)
                lineTo(baseX + sweep - 55f, -40f)
                lineTo(baseX + sweep + 55f, -40f)
                lineTo(baseX + 8f, horizonY)
                close()
            }
            drawPath(
                beamPath,
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, ambientTint.copy(alpha = 0.14f)),
                    startY = 0f,
                    endY = horizonY
                )
            )
        }

        // Hot Air Balloons in Alps/Harbor
        if (track.hasBalloons) {
            listOf(0.22f to 0.18f, 0.74f to 0.14f, 0.86f to 0.26f).forEachIndexed { i, (bx, by) ->
                val cx = w * bx + sin(sim.elapsedSec * 0.3f + i) * 18f
                val cy = h * by + sin(sim.elapsedSec * 0.4f + i * 2f) * 8f
                val bColor = listOf(Color(0xFFFF6D00), Color(0xFF00E5FF), Color(0xFFFFD600))[i]
                drawCircle(bColor.copy(alpha = 0.75f), radius = 14f, center = Offset(cx, cy))
                drawRect(Color(0xFF263238), topLeft = Offset(cx - 3f, cy + 16f), size = Size(6f, 5f))
            }
        }

        // 2. Ground plane behind road
        drawRect(
            color = if (track.weather == WeatherType.SNOW_ICE) Color(0xFF1A2538) else Color(0xFF080C15),
            topLeft = Offset(-w * 0.25f, horizonY),
            size = Size(w * 1.5f, h * 0.85f)
        )

        // 3. Perspective-Projected Road Strips (Back to Front)
        val drawStrips = 72
        val baseSegZ = sim.playerZ
        val roadBottomHalfW = w * 0.76f * (1f + snap.fovBoost * 0.35f) * photoZoom
        val vanishXBase = w * 0.5f + shakeX + photoPanX * 90f
        var cumCurve = 0f

        data class ProjSlice(val y: Float, val cx: Float, val halfW: Float, val z: Float, val isTunnel: Boolean, val hasBridge: Boolean)

        val slices = ArrayList<ProjSlice>(drawStrips + 1)
        for (i in 0..drawStrips) {
            val depth = i.toFloat() / drawStrips // 0 near bottom, 1 at horizon
            val persp = 1f - depth
            val pPow = persp * persp
            val worldZ = baseSegZ + depth * depth * 320f
            val seg = sim.segmentAt(worldZ)
            cumCurve += seg.curve * depth * 0.085f
            val y = horizonY + (h * 1.08f - horizonY) * pPow + seg.hill * depth * 22f + shakeY
            val cx = vanishXBase + cumCurve * w * 0.45f - sim.playerX * roadBottomHalfW * 0.52f * pPow
            val hw = (roadBottomHalfW * pPow).coerceAtLeast(18f)
            slices.add(ProjSlice(y, cx, hw, worldZ, seg.isTunnel, seg.hasBridgeArch))
        }

        // Draw strips from horizon (drawStrips) down to camera (0)
        for (i in drawStrips - 1 downTo 0) {
            val far = slices[i + 1]
            val near = slices[i]
            val stripeIndex = (near.z / 9f).toInt()
            val alt = stripeIndex % 2 == 0

            // Shoulder rumble strips
            val rumbleScale = 1.13f
            val shPath = Path().apply {
                moveTo(far.cx - far.halfW * rumbleScale, far.y)
                lineTo(far.cx + far.halfW * rumbleScale, far.y)
                lineTo(near.cx + near.halfW * rumbleScale, near.y + 1.5f)
                lineTo(near.cx - near.halfW * rumbleScale, near.y + 1.5f)
                close()
            }
            drawPath(shPath, if (alt) shoulderA else shoulderB)

            // Main Asphalt Road surface
            val rPath = Path().apply {
                moveTo(far.cx - far.halfW, far.y)
                lineTo(far.cx + far.halfW, far.y)
                lineTo(near.cx + near.halfW, near.y + 1.5f)
                lineTo(near.cx - near.halfW, near.y + 1.5f)
                close()
            }
            drawPath(rPath, if (alt) roadLight else roadDark)

            // Wet Asphalt Neon Specular Reflection Ribbon (Tokyo Rain / Alps Ice)
            if (track.weather == WeatherType.RAIN_NEON || track.weather == WeatherType.SNOW_ICE) {
                val sheenAlpha = if (alt) 0.14f else 0.06f
                val refPath = Path().apply {
                    moveTo(far.cx - far.halfW * 0.48f, far.y)
                    lineTo(far.cx + far.halfW * 0.48f, far.y)
                    lineTo(near.cx + near.halfW * 0.48f, near.y + 1f)
                    lineTo(near.cx - near.halfW * 0.48f, near.y + 1f)
                    close()
                }
                drawPath(refPath, ambientTint.copy(alpha = sheenAlpha))
            }

            // Lane dividers (4 racing lanes)
            if (alt && i < drawStrips - 6) {
                listOf(-0.5f, 0f, 0.5f).forEach { lane ->
                    val lxNear = near.cx + near.halfW * lane
                    val lxFar = far.cx + far.halfW * lane
                    drawLine(
                        color = if (lane == 0f) Color(0xCCFFFFFF) else Color(0x6600E5FF),
                        start = Offset(lxFar, far.y),
                        end = Offset(lxNear, near.y),
                        strokeWidth = ((1f - i.toFloat() / drawStrips) * 4.5f).coerceAtLeast(1f)
                    )
                }
            }

            // Neon Side Guardrail Glows & Light Poles
            if (stripeIndex % 3 == 0 && i < drawStrips - 4) {
                val poleH = (near.y - horizonY) * 0.55f
                if (poleH > 8f) {
                    drawLine(
                        color = Color(0xFF1F2937),
                        start = Offset(near.cx - near.halfW * 1.15f, near.y),
                        end = Offset(near.cx - near.halfW * 1.15f, near.y - poleH),
                        strokeWidth = (poleH * 0.04f).coerceAtLeast(1.5f)
                    )
                    drawCircle(
                        color = guardGlow.copy(alpha = 0.85f),
                        radius = (poleH * 0.08f).coerceAtLeast(2.5f),
                        center = Offset(near.cx - near.halfW * 1.05f, near.y - poleH)
                    )
                    drawLine(
                        color = Color(0xFF1F2937),
                        start = Offset(near.cx + near.halfW * 1.15f, near.y),
                        end = Offset(near.cx + near.halfW * 1.15f, near.y - poleH),
                        strokeWidth = (poleH * 0.04f).coerceAtLeast(1.5f)
                    )
                    drawCircle(
                        color = guardGlow.copy(alpha = 0.85f),
                        radius = (poleH * 0.08f).coerceAtLeast(2.5f),
                        center = Offset(near.cx + near.halfW * 1.05f, near.y - poleH)
                    )
                }
            }

            // Tunnel Arches
            if (near.isTunnel && stripeIndex % 4 == 0 && i < drawStrips - 3) {
                drawArc(
                    color = Color(0xFF101624).copy(alpha = 0.82f),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(near.cx - near.halfW * 1.25f, near.y - near.halfW * 0.9f),
                    size = Size(near.halfW * 2.5f, near.halfW * 1.6f),
                    style = Stroke(width = (near.halfW * 0.14f).coerceAtLeast(5f))
                )
                drawArc(
                    color = Color(0xFFFFD600).copy(alpha = 0.45f),
                    startAngle = 210f,
                    sweepAngle = 120f,
                    useCenter = false,
                    topLeft = Offset(near.cx - near.halfW * 1.12f, near.y - near.halfW * 0.82f),
                    size = Size(near.halfW * 2.24f, near.halfW * 1.44f),
                    style = Stroke(width = 3f)
                )
            }
        }

        // Helper function to project world (lateralX, worldZ) -> screen (Offset, scale)
        fun project(latX: Float, worldZ: Float): Triple<Float, Float, Float>? {
            val dz = worldZ - sim.playerZ
            if (dz < 2f || dz > 280f) return null
            val depth = kotlin.math.sqrt(dz / 320f).coerceIn(0f, 1f)
            val persp = 1f - depth
            val pPow = persp * persp
            val idx = (depth * (drawStrips - 1)).toInt().coerceIn(0, drawStrips - 1)
            val slice = slices[idx]
            val sx = slice.cx + latX * slice.halfW * 0.82f
            val sy = slice.y
            return Triple(sx, sy, pPow.coerceAtLeast(0.08f))
        }

        // 4. Permanent Tire Skidmarks on Asphalt
        for (sk in sim.skidMarks) {
            if (!sk.active) continue
            val pr = project(sk.lateralX, sk.trackZ) ?: continue
            val len = pr.third * 14f
            drawLine(
                color = Color(0xFF06070A).copy(alpha = sk.alpha * pr.third),
                start = Offset(pr.first, pr.second),
                end = Offset(pr.first, pr.second + len),
                strokeWidth = (pr.third * 12f).coerceAtLeast(1.5f)
            )
        }

        // 5. Road Props (Ramps, Drift Gates, Smashables, Nitro Bottles, Spike Strips)
        val visibleProps = sim.props
            .filter { !it.smashed && it.z > sim.playerZ + 4f && it.z < sim.playerZ + 260f }
            .sortedByDescending { it.z }

        for (p in visibleProps) {
            val pr = project(p.lateralX, p.z) ?: continue
            val (px, py, sc) = pr
            val pw = w * 0.24f * sc
            val ph = pw * 0.55f
            when (p.kind) {
                PropKind.BARREL_RAMP, PropKind.FLAT_SPIN_RAMP -> {
                    val rampColor = if (p.kind == PropKind.BARREL_RAMP) Color(0xFFFFD600) else Color(0xFF00E5FF)
                    val rampPath = Path().apply {
                        moveTo(px - pw * 0.55f, py)
                        lineTo(px + pw * 0.55f, py)
                        lineTo(px + pw * 0.42f, py - ph * (if (p.kind == PropKind.BARREL_RAMP) 0.9f else 0.55f))
                        lineTo(px - pw * 0.42f, py - ph * 0.25f)
                        close()
                    }
                    drawPath(rampPath, rampColor.copy(alpha = 0.85f))
                    drawPath(rampPath, Color.White, style = Stroke(width = (2.5f * sc).coerceAtLeast(1f)))
                }
                PropKind.DRIFT_GATE -> {
                    drawRoundRect(
                        color = Color(0xFF00E676).copy(alpha = 0.85f),
                        topLeft = Offset(px - pw * 0.55f, py - ph * 1.4f),
                        size = Size(pw * 1.1f, ph * 1.4f),
                        cornerRadius = CornerRadius(6f, 6f),
                        style = Stroke(width = (4f * sc).coerceAtLeast(1.5f))
                    )
                    drawRect(
                        Color(0x3300E676),
                        topLeft = Offset(px - pw * 0.55f, py - ph * 1.4f),
                        size = Size(pw * 1.1f, ph * 1.4f)
                    )
                }
                PropKind.NITRO_BOTTLE -> {
                    drawCircle(Color(0x4400E5FF), radius = pw * 0.34f, center = Offset(px, py - ph * 0.55f))
                    drawRoundRect(
                        color = Color(0xFF00E5FF),
                        topLeft = Offset(px - pw * 0.14f, py - ph * 0.95f),
                        size = Size(pw * 0.28f, ph * 0.65f),
                        cornerRadius = CornerRadius(pw * 0.12f, pw * 0.12f)
                    )
                }
                PropKind.SMASH_BARRIER -> {
                    drawRoundRect(
                        color = Color(0xFFFF6D00),
                        topLeft = Offset(px - pw * 0.45f, py - ph * 0.65f),
                        size = Size(pw * 0.9f, ph * 0.65f),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                    drawLine(Color.White, Offset(px - pw * 0.4f, py - ph * 0.4f), Offset(px + pw * 0.4f, py - ph * 0.4f), strokeWidth = (3f * sc).coerceAtLeast(1f))
                }
                PropKind.SMASH_CONE -> {
                    val cPath = Path().apply {
                        moveTo(px, py - ph * 0.7f)
                        lineTo(px + pw * 0.16f, py)
                        lineTo(px - pw * 0.16f, py)
                        close()
                    }
                    drawPath(cPath, Color(0xFFFF5722))
                }
                PropKind.SPIKE_STRIP -> {
                    drawRect(
                        Color(0xFFFF1744),
                        topLeft = Offset(px - pw * 0.65f, py - 6f * sc),
                        size = Size(pw * 1.3f, 8f * sc)
                    )
                }
                PropKind.SHORTCUT_ARCH -> {
                    drawRoundRect(
                        color = Color(0xFFE040FB),
                        topLeft = Offset(px - pw * 1.2f, py - ph * 1.8f),
                        size = Size(pw * 2.4f, ph * 0.22f),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                }
            }
        }

        // 6. Rivals, Police Interceptors & Ghost Car sorted back-to-front
        val visibleRivals = sim.rivals
            .filter { it.z > sim.playerZ - 1f && it.z < sim.playerZ + 250f }
            .sortedByDescending { it.z }

        for (r in visibleRivals) {
            val pr = project(r.lateralX, r.z) ?: continue
            val (rx, ry, sc) = pr
            val rWidth = (w * 0.34f * sc).coerceIn(22f, w * 0.38f)

            drawHypercarRearView(
                center = Offset(rx, ry - rWidth * 0.18f),
                widthPx = rWidth,
                spec = r.spec,
                ownedCar = null,
                steerRoll = if (r.wreckedTimer > 0f) r.spinAngle * 0.05f else 0f,
                wheelRot = r.wheelRot,
                brakeGlow = r.brakeGlow,
                isPolice = r.isPolice,
                isGhost = r.isGhost,
                policeFlashPhase = sim.elapsedSec,
                flatSpinDeg = if (r.wreckedTimer > 0f) r.spinAngle else 0f
            )

            // Floating Opponent Position Badge (NFS No Limits Signature!)
            if (sc > 0.2f && !r.isPolice && r.wreckedTimer <= 0f) {
                val badgeText = if (r.isGhost) "GHOST" else when (r.rank) {
                    1 -> "1st"; 2 -> "2nd"; 3 -> "3rd"; else -> "${r.rank}th"
                }
                val badgeColor = if (r.isGhost) Color(0xFF00E5FF) else Color(0xFFFF6D00)
                val badgeY = ry - rWidth * 0.62f
                drawRoundRect(
                    color = Color(0xCC0A0F1A),
                    topLeft = Offset(rx - 22f, badgeY - 12f),
                    size = Size(44f, 20f),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                drawRoundRect(
                    color = badgeColor,
                    topLeft = Offset(rx - 22f, badgeY - 12f),
                    size = Size(44f, 20f),
                    cornerRadius = CornerRadius(10f, 10f),
                    style = Stroke(1.5f)
                )
                val measured = textMeasurer.measure(
                    text = badgeText,
                    style = TextStyle(
                        fontFamily = OrbitronFontFamily,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                )
                drawText(
                    measured,
                    topLeft = Offset(rx - measured.size.width / 2f, badgeY - measured.size.height / 2f - 2f)
                )
            }
        }

        // 7. Player Hypercar (Chase / Cinematic / Finish Orbit)
        if (cameraMode != CameraMode.COCKPIT) {
            val playerW = when (cameraMode) {
                CameraMode.CINEMATIC -> w * 0.42f
                else -> w * 0.36f
            }
            val playerCenter = Offset(
                x = w * 0.5f + shakeX * 0.5f,
                y = h * 0.77f - sim.playerY * 32f + shakeY * 0.5f
            )
            // Volumetric Headlight Cones cast ahead on wet asphalt
            val beamColor = if (sim.infectedActive) Color(0xFF76FF03) else Color(0xFF80D8FF)
            listOf(-1f, 1f).forEach { side ->
                val conePath = Path().apply {
                    moveTo(playerCenter.x + side * playerW * 0.32f, playerCenter.y - playerW * 0.08f)
                    lineTo(playerCenter.x + side * playerW * 0.65f, horizonY + 35f)
                    lineTo(playerCenter.x + side * playerW * 0.10f, horizonY + 35f)
                    close()
                }
                drawPath(
                    conePath,
                    brush = Brush.verticalGradient(
                        colors = listOf(beamColor.copy(alpha = 0.0f), beamColor.copy(alpha = 0.12f)),
                        startY = horizonY,
                        endY = playerCenter.y
                    )
                )
            }

            drawHypercarRearView(
                center = playerCenter,
                widthPx = playerW,
                spec = sim.playerSpec,
                ownedCar = sim.ownedCar,
                steerRoll = sim.playerRoll,
                pitchOffset = sim.playerPitch,
                wheelRot = sim.wheelRotation,
                brakeGlow = sim.brakeGlow,
                nitroState = sim.nitroState,
                backfireFlash = sim.backfireFlash,
                spoilerLift = sim.aeroSpoilerLift,
                infectedActive = sim.infectedActive,
                shieldActive = sim.shieldTimer > 0f,
                barrelRollDeg = sim.barrelRollDeg,
                flatSpinDeg = sim.flatSpinDeg,
                highlightSweep = sin(sim.elapsedSec * 1.4f),
                yawAngle = if (sim.phase == RacePhase.FINISHED) sim.finishOrbitAngle else 0f
            )
        }

        // 8. Sonic Boom Shockwave Ring
        if (sim.sonicRingTimer > 0f) {
            val expand = (1f - sim.sonicRingTimer / 0.7f).coerceIn(0f, 1f)
            drawCircle(
                color = (if (sim.nitroState == NitroState.SHOCKWAVE) Color(0xFFE040FB) else Color(0xFF00E5FF))
                    .copy(alpha = (1f - expand) * 0.78f),
                radius = w * (0.12f + expand * 0.72f),
                center = Offset(w * 0.5f, h * 0.70f),
                style = Stroke(width = (14f * (1f - expand)).coerceAtLeast(2f))
            )
        }

        // 9. Object-Pooled Particles (Sparks, Smoke, Spray, Debris, Fireworks, Rain, Snow)
        for (p in sim.particles) {
            if (!p.active) continue
            val lifeRatio = (p.life / p.maxLife).coerceIn(0f, 1f)
            val color = Color(p.colorArgb).copy(alpha = Color(p.colorArgb).alpha * lifeRatio)
            val px = w * 0.5f + (p.x - sim.playerX * 0.5f) * w * 0.42f
            val py = when (p.kind) {
                ParticleKind.FIREWORK -> h * 0.24f - p.y * 120f
                ParticleKind.RAIN, ParticleKind.SNOW -> h * (1f - p.y * 0.65f)
                else -> h * 0.78f - p.y * 95f
            }
            when (p.kind) {
                ParticleKind.RAIN -> drawLine(color, Offset(px, py), Offset(px + snap.cameraDutchDeg * 1.5f, py + 22f), strokeWidth = 1.6f)
                ParticleKind.WIND_STREAK -> drawLine(color, Offset(px, py), Offset(px, py + 45f), strokeWidth = 2.2f, cap = StrokeCap.Round)
                else -> drawCircle(color, radius = (p.size * (0.4f + lifeRatio * 0.9f)).coerceAtLeast(1.2f), center = Offset(px, py))
            }
        }
    }

    // 10. Peripheral Speed Lines (High Speed & Nitro Boost Juice)
    if (snap.speedLinesAlpha > 0.08f && sim.phase == RacePhase.RACING) {
        val alpha = snap.speedLinesAlpha.coerceAtMost(0.68f)
        val lineColor = when (sim.nitroState) {
            NitroState.SHOCKWAVE -> Color(0xFFE040FB)
            NitroState.PERFECT -> Color(0xFFFF1744)
            NitroState.AMBER -> Color(0xFFFFEA00)
            else -> Color(0xFF80D8FF)
        }
        val cx = w * 0.5f
        val cy = h * 0.48f
        for (i in 0 until 18) {
            val ang = (i / 18f) * 6.28318f + sin(sim.elapsedSec * 20f + i) * 0.04f
            val innerR = w * 0.34f
            val outerR = w * (0.58f + ((sim.elapsedSec * 5f + i) % 0.16f))
            drawLine(
                color = lineColor.copy(alpha = alpha * 0.45f),
                start = Offset(cx + kotlin.math.cos(ang) * innerR, cy + kotlin.math.sin(ang) * innerR * 0.7f),
                end = Offset(cx + kotlin.math.cos(ang) * outerR, cy + kotlin.math.sin(ang) * outerR * 0.7f),
                strokeWidth = 2.4f,
                cap = StrokeCap.Round
            )
        }
    }

    // 11. Cockpit View Overlay
    if (cameraMode == CameraMode.COCKPIT && sim.phase != RacePhase.FINISHED) {
        drawCockpitOverlay(
            steerAngle = sim.steeringVisual,
            rpmRatio = snap.rpmRatio,
            speedKmh = snap.speedKmh,
            isRaining = track.weather == WeatherType.RAIN_NEON,
            timeSec = sim.elapsedSec
        )
    }

    // 12. Photo Mode Color Grading Filter
    if (photoFilterTint != Color.Transparent) {
        drawRect(photoFilterTint.copy(alpha = 0.22f))
    }
}
