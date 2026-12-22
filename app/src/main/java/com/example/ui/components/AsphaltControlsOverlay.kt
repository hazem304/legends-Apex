package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.ControlMode
import com.example.engine.NitroState
import com.example.engine.RaceSnapshot
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NitroAmber
import com.example.ui.theme.RaceCrimson
import com.example.ui.theme.RajdhaniFontFamily
import com.example.ui.theme.ShockMagenta

/**
 * Authentic Asphalt 8 & 9 touch controls supporting:
 * 1. TILT_TAP (Gyroscope steering + Left half Brake/Drift + Right half Nitro/Shockwave)
 * 2. BUTTONS (Left: Steer L/R + Drift; Right arc: Giant Nitro, 360° Spin, EMP Shield, Look Back)
 * 3. TOUCH_DRIVE (One-hand lane switch + Drift + Shockwave)
 */
@Composable
fun AsphaltControlsOverlay(
    mode: ControlMode,
    scaleFactor: Float,
    opacity: Float,
    snap: RaceSnapshot,
    onSteerChange: (Float) -> Unit,
    onBrakeChange: (Boolean) -> Unit,
    onDriftTap: () -> Unit,
    onNitroChange: (Boolean) -> Unit,
    onNitroTap: () -> Unit,
    onShieldTap: () -> Unit,
    onCameraTap: () -> Unit,
    onTouchDriveShift: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val sz = scaleFactor.coerceIn(0.65f, 1.35f)
    val al = opacity.coerceIn(0.35f, 1.0f)

    Box(modifier = modifier.fillMaxSize()) {
        when (mode) {
            ControlMode.TILT_TAP -> {
                Row(modifier = Modifier.fillMaxSize()) {
                    // Right half (RTL start): Nitro + double-tap Shockwave
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onPress = {
                                        onNitroTap()
                                        onNitroChange(true)
                                        tryAwaitRelease()
                                        onNitroChange(false)
                                    }
                                )
                            },
                        contentAlignment = Alignment.BottomStart
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(18.dp)
                                .alpha(al * 0.72f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Filled.Bolt, contentDescription = "نيترو", tint = NeonCyan, modifier = Modifier.size(32.dp))
                            Text("المس للنيترو / مرتين للصدمة", fontFamily = CairoFontFamily, fontSize = 11.sp, color = Color.White)
                        }
                    }

                    // Left half (RTL end): Brake / Drift + double-tap 360°
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onPress = {
                                        onDriftTap()
                                        onBrakeChange(true)
                                        tryAwaitRelease()
                                        onBrakeChange(false)
                                    }
                                )
                            },
                        contentAlignment = Alignment.BottomEnd
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(18.dp)
                                .alpha(al * 0.72f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Filled.RotateRight, contentDescription = "دريفت", tint = NitroAmber, modifier = Modifier.size(32.dp))
                            Text("المس للدريفت / مرتين 360°", fontFamily = CairoFontFamily, fontSize = 11.sp, color = Color.White)
                        }
                    }
                }
            }

            ControlMode.BUTTONS -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .alpha(al),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    // Right thumb arc (RTL start): Giant Nitro + 360° Spin + EMP Shield + Cam
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ActionOrb(
                                size = (50 * sz).dp,
                                borderColor = if (snap.shieldPct >= 1f) NeonCyan else Color(0x55FFFFFF),
                                fillBrush = Brush.radialGradient(
                                    colors = listOf(
                                        if (snap.shieldPct >= 1f) NeonCyan.copy(alpha = 0.4f) else Color(0xAA0C1322),
                                        Color(0xCC060911)
                                    )
                                ),
                                testTag = "shield_button",
                                onPressStart = onShieldTap,
                                onPressEnd = {}
                            ) {
                                Icon(Icons.Filled.Shield, contentDescription = "درع EMP", tint = if (snap.shieldPct >= 1f) NeonCyan else Color(0xFF94A3B8), modifier = Modifier.size(22.dp))
                            }
                            ActionOrb(
                                size = (50 * sz).dp,
                                borderColor = Color(0x66FFFFFF),
                                fillBrush = Brush.radialGradient(colors = listOf(Color(0xAA162036), Color(0xCC070B14))),
                                testTag = "look_camera_button",
                                onPressStart = onCameraTap,
                                onPressEnd = {}
                            ) {
                                Icon(Icons.Filled.Videocam, contentDescription = "الكاميرا", tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ActionOrb(
                                size = (56 * sz).dp,
                                borderColor = NitroAmber,
                                fillBrush = Brush.radialGradient(colors = listOf(NitroAmber.copy(alpha = 0.35f), Color(0xCC0B101D))),
                                testTag = "spin360_button",
                                onPressStart = {
                                    onDriftTap()
                                    onBrakeChange(true)
                                },
                                onPressEnd = { onBrakeChange(false) }
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Filled.RotateRight, contentDescription = "360°", tint = NitroAmber, modifier = Modifier.size(22.dp))
                                    Text("360°", fontFamily = RajdhaniFontFamily, fontWeight = FontWeight.Bold, fontSize = 9.sp, color = Color.White)
                                }
                            }
                            val shockReady = snap.nitroPct >= 0.98f || snap.nitroState == NitroState.SHOCKWAVE
                            val nitroBorder = if (shockReady) ShockMagenta else if (snap.isPerfectNitroWindow) RaceCrimson else NeonCyan
                            ActionOrb(
                                size = (82 * sz).dp,
                                borderColor = nitroBorder,
                                fillBrush = Brush.radialGradient(
                                    colors = listOf(nitroBorder.copy(alpha = 0.48f), Color(0xDD090F1E))
                                ),
                                testTag = "nitro_button",
                                onPressStart = {
                                    onNitroTap()
                                    onNitroChange(true)
                                },
                                onPressEnd = { onNitroChange(false) }
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Filled.Bolt, contentDescription = "نيترو", tint = Color.White, modifier = Modifier.size(30.dp))
                                    Text(
                                        text = if (shockReady) "SHOCK" else "NITRO",
                                        fontFamily = RajdhaniFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        color = nitroBorder
                                    )
                                }
                            }
                        }
                    }

                    // Left thumb (RTL end): Steering Arrows + Large Brake/Drift pedal
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ActionOrb(
                                size = (64 * sz).dp,
                                borderColor = NeonCyan.copy(alpha = 0.8f),
                                fillBrush = Brush.radialGradient(colors = listOf(Color(0xBB10213A), Color(0xDD070C17))),
                                testTag = "steer_right_button",
                                onPressStart = { onSteerChange(1f) },
                                onPressEnd = { onSteerChange(0f) }
                            ) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "يمين", tint = Color.White, modifier = Modifier.size(34.dp))
                            }
                            ActionOrb(
                                size = (64 * sz).dp,
                                borderColor = NeonCyan.copy(alpha = 0.8f),
                                fillBrush = Brush.radialGradient(colors = listOf(Color(0xBB10213A), Color(0xDD070C17))),
                                testTag = "steer_left_button",
                                onPressStart = { onSteerChange(-1f) },
                                onPressEnd = { onSteerChange(0f) }
                            ) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "يسار", tint = Color.White, modifier = Modifier.size(34.dp))
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        // Brake / Drift bar
                        var driftPressed by remember { mutableStateOf(false) }
                        Box(
                            modifier = Modifier
                                .size(width = (138 * sz).dp, height = (48 * sz).dp.coerceAtLeast(48.dp))
                                .scale(if (driftPressed) 0.94f else 1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(RaceCrimson.copy(alpha = 0.45f), NitroAmber.copy(alpha = 0.45f))
                                    )
                                )
                                .border(1.5.dp, if (driftPressed) Color.White else NitroAmber, RoundedCornerShape(14.dp))
                                .pointerInput(Unit) {
                                    detectTapGestures(
                                        onPress = {
                                            driftPressed = true
                                            onDriftTap()
                                            onBrakeChange(true)
                                            tryAwaitRelease()
                                            driftPressed = false
                                            onBrakeChange(false)
                                        }
                                    )
                                }
                                .testTag("drift_brake_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "فرامل / دريفت",
                                fontFamily = CairoFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            ControlMode.TOUCH_DRIVE -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 20.dp, vertical = 18.dp)
                        .alpha(al),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    ActionOrb(
                        size = (76 * sz).dp,
                        borderColor = if (snap.nitroPct >= 0.98f) ShockMagenta else NeonCyan,
                        fillBrush = Brush.radialGradient(colors = listOf(NeonCyan.copy(alpha = 0.42f), Color(0xDD090F1E))),
                        testTag = "td_nitro_button",
                        onPressStart = { onNitroTap(); onNitroChange(true) },
                        onPressEnd = { onNitroChange(false) }
                    ) {
                        Icon(Icons.Filled.Bolt, contentDescription = "نيترو", tint = Color.White, modifier = Modifier.size(32.dp))
                    }

                    // Lane Switch Pills
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xAA080D18))
                            .border(1.dp, NeonCyan.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        ActionOrb(
                            size = 50.dp,
                            borderColor = NeonCyan,
                            fillBrush = Brush.radialGradient(colors = listOf(Color(0x88102840), Color(0xCC060A12))),
                            testTag = "td_lane_right",
                            onPressStart = { onTouchDriveShift(1) },
                            onPressEnd = {}
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "مسار يمين", tint = Color.White)
                        }
                        Spacer(Modifier.width(4.dp))
                        ActionOrb(
                            size = 50.dp,
                            borderColor = NeonCyan,
                            fillBrush = Brush.radialGradient(colors = listOf(Color(0x88102840), Color(0xCC060A12))),
                            testTag = "td_lane_left",
                            onPressStart = { onTouchDriveShift(-1) },
                            onPressEnd = {}
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "مسار يسار", tint = Color.White)
                        }
                    }

                    ActionOrb(
                        size = (64 * sz).dp,
                        borderColor = NitroAmber,
                        fillBrush = Brush.radialGradient(colors = listOf(NitroAmber.copy(alpha = 0.42f), Color(0xDD090F1E))),
                        testTag = "td_drift_button",
                        onPressStart = { onDriftTap(); onBrakeChange(true) },
                        onPressEnd = { onBrakeChange(false) }
                    ) {
                        Icon(Icons.Filled.RotateRight, contentDescription = "دريفت", tint = Color.White, modifier = Modifier.size(28.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionOrb(
    size: Dp,
    borderColor: Color,
    fillBrush: Brush,
    testTag: String,
    onPressStart: () -> Unit,
    onPressEnd: () -> Unit,
    content: @Composable () -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    val clampedSize = size.coerceAtLeast(48.dp)
    Box(
        modifier = Modifier
            .size(clampedSize)
            .scale(if (pressed) 0.91f else 1f)
            .clip(CircleShape)
            .background(fillBrush)
            .border(if (pressed) 2.5.dp else 1.5.dp, if (pressed) Color.White else borderColor, CircleShape)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        onPressStart()
                        tryAwaitRelease()
                        pressed = false
                        onPressEnd()
                    }
                )
            }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}
