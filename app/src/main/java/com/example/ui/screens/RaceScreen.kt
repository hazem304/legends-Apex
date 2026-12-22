package com.example.ui.screens

import android.content.Context
import android.graphics.BitmapFactory
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.SoundEngine
import com.example.data.models.CameraMode
import com.example.data.models.ControlMode
import com.example.data.models.EventMode
import com.example.data.models.HypercarSpec
import com.example.data.models.OwnedCar
import com.example.data.models.PlayerProfile
import com.example.data.models.TrackSpec
import com.example.engine.RacePhase
import com.example.engine.RaceSnapshot
import com.example.engine.RacingSimulation
import com.example.engine.drawRacingScene
import com.example.ui.components.AsphaltControlsOverlay
import com.example.ui.components.RaceTopHud
import com.example.ui.components.SupercarSpeedometerHud
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NitroAmber
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.RaceCrimson
import com.example.ui.theme.ShockMagenta
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VictoryGold

@Composable
fun RaceScreen(
    track: TrackSpec,
    eventMode: EventMode,
    playerSpec: HypercarSpec,
    ownedCar: OwnedCar?,
    profile: PlayerProfile,
    ghostTimeMs: Long?,
    soundEngine: SoundEngine,
    onToggleFullscreen: () -> Unit,
    onFinishRace: (RaceSnapshot) -> Unit,
    onExitRace: () -> Unit
) {
    val context = LocalContext.current
    val textMeasurer = rememberTextMeasurer()
    val focusRequester = remember { FocusRequester() }
    val controlMode = profile.parsedControlMode()

    val backdropBitmap = remember(track.backdropRes) {
        try {
            BitmapFactory.decodeResource(context.resources, track.backdropRes)?.asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }

    val sim = remember(track.id, eventMode, playerSpec.id) {
        RacingSimulation(track, eventMode, playerSpec, ownedCar, ghostTimeMs).apply {
            touchDriveEnabled = (controlMode == ControlMode.TOUCH_DRIVE)
            onBackfire = { soundEngine.triggerBackfire() }
            onImpact = { heavy -> soundEngine.triggerImpact(heavy) }
            onCallout = { text -> soundEngine.speakArabicCallout(text) }
        }
    }

    var snap by remember { mutableStateOf(sim.snapshot()) }
    var frameTick by remember { mutableLongStateOf(0L) }
    var cameraMode by remember { mutableStateOf(CameraMode.CHASE) }
    var savedFinishOnce by remember { mutableStateOf(false) }

    // Photo mode orbit controls
    var photoPanX by remember { mutableFloatStateOf(0f) }
    var photoZoom by remember { mutableFloatStateOf(1f) }
    var photoFilter by remember { mutableStateOf(Color.Transparent) }

    BackHandler {
        when (sim.phase) {
            RacePhase.RACING -> sim.phase = RacePhase.PAUSED
            RacePhase.PHOTO_MODE -> sim.phase = RacePhase.RACING
            else -> onExitRace()
        }
    }

    // Start & manage procedural engine sound loop
    DisposableEffect(Unit) {
        soundEngine.exhaustTone = ownedCar?.parsedExhaustTone() ?: playerSpec.defaultExhaust
        soundEngine.soundEnabled = profile.soundEnabled
        soundEngine.musicEnabled = profile.musicEnabled
        soundEngine.hapticsEnabled = profile.hapticsEnabled
        soundEngine.startEngineLoop()
        onDispose {
            soundEngine.stopEngineLoop()
            soundEngine.sirenLevel = 0
        }
    }

    // Gyroscope / Accelerometer steering for TILT_TAP using DisplayManager rotation API
    DisposableEffect(controlMode) {
        if (controlMode != ControlMode.TILT_TAP) {
            onDispose {}
        } else {
            val sensorMgr = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
            val accel = sensorMgr.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            val displayMgr = context.getSystemService(DisplayManager::class.java)
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val rot = displayMgr?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
                    val tiltRaw = when (rot) {
                        Surface.ROTATION_90 -> event.values[1]
                        Surface.ROTATION_270 -> -event.values[1]
                        else -> -event.values[0]
                    }
                    sim.inputSteer = (tiltRaw / 5.2f).coerceIn(-1f, 1f)
                }
                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            if (accel != null) {
                sensorMgr.registerListener(listener, accel, SensorManager.SENSOR_DELAY_GAME)
            }
            onDispose { sensorMgr.unregisterListener(listener) }
        }
    }

    // 60 FPS Game Loop
    LaunchedEffect(sim) {
        focusRequester.requestFocus()
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                val dt = if (lastNanos == 0L) 0.016f else ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = nanos
                sim.step(dt)
                val nextSnap = sim.snapshot()
                snap = nextSnap
                frameTick = nanos

                // Push live telemetry into SoundEngine
                soundEngine.rpmRatio = nextSnap.rpmRatio
                soundEngine.speedRatio = (nextSnap.speedKmh / 400f).coerceIn(0f, 1f)
                soundEngine.drifting = nextSnap.drifting && nextSnap.phase == RacePhase.RACING
                soundEngine.nitroStage = nextSnap.nitroState.stageInt
                soundEngine.sirenLevel = if (nextSnap.phase == RacePhase.RACING) nextSnap.heatLevel else 0

                if (nextSnap.phase == RacePhase.FINISHED && !savedFinishOnce) {
                    savedFinishOnce = true
                    onFinishRace(nextSnap)
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { ev ->
                val down = ev.type == KeyEventType.KeyDown
                when (ev.key) {
                    Key.DirectionLeft, Key.A -> { sim.inputSteer = if (down) -1f else 0f; true }
                    Key.DirectionRight, Key.D -> { sim.inputSteer = if (down) 1f else 0f; true }
                    Key.Spacebar -> { if (down) sim.onNitroPressed(); sim.inputNitro = down; true }
                    Key.ShiftLeft, Key.ShiftRight, Key.S, Key.DirectionDown -> { if (down) sim.onDriftPressed(); sim.inputBrake = down; true }
                    Key.E -> { if (down) sim.activateShield(); true }
                    Key.C -> { if (down) cameraMode = CameraMode.entries[(cameraMode.ordinal + 1) % CameraMode.entries.size]; true }
                    Key.R -> { if (down) sim.instantReset(); true }
                    Key.P -> { if (down) sim.phase = if (sim.phase == RacePhase.PHOTO_MODE) RacePhase.RACING else RacePhase.PHOTO_MODE; true }
                    Key.F -> { if (down) onToggleFullscreen(); true }
                    else -> false
                }
            }
            .then(
                if (snap.phase == RacePhase.PHOTO_MODE) {
                    Modifier.pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            photoPanX = (photoPanX + pan.x * 0.004f).coerceIn(-1.5f, 1.5f)
                            photoZoom = (photoZoom * zoom).coerceIn(0.85f, 1.75f)
                        }
                    }
                } else Modifier
            )
    ) {
        // 1. Live 60 FPS 3D-Perspective Canvas Scene
        Canvas(modifier = Modifier.fillMaxSize()) {
            // touch frameTick so Compose redraws smoothly each frame
            if (frameTick >= 0L) {
                drawRacingScene(
                    sim = sim,
                    backdrop = backdropBitmap,
                    cameraMode = cameraMode,
                    textMeasurer = textMeasurer,
                    photoPanX = if (snap.phase == RacePhase.PHOTO_MODE) photoPanX else 0f,
                    photoZoom = if (snap.phase == RacePhase.PHOTO_MODE) photoZoom else 1f,
                    photoFilterTint = if (snap.phase == RacePhase.PHOTO_MODE) photoFilter else Color.Transparent
                )
            }
        }

        // 2. Racing HUD Overlay (hidden in Photo Mode)
        if (snap.phase == RacePhase.RACING || snap.phase == RacePhase.COUNTDOWN) {
            RaceTopHud(
                snap = snap,
                onPause = { sim.phase = RacePhase.PAUSED },
                onReset = { sim.instantReset() },
                onPhotoMode = { sim.phase = RacePhase.PHOTO_MODE },
                onCycleCamera = {
                    cameraMode = CameraMode.entries[(cameraMode.ordinal + 1) % CameraMode.entries.size]
                },
                onToggleFullscreen = onToggleFullscreen,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            )

            // Bottom-Center Glassmorphic Supercar Speedometer (NFS No Limits / Bugatti style)
            SupercarSpeedometerHud(
                snap = snap,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(bottom = 14.dp)
            )

            // Authentic Asphalt Controls Overlay
            AsphaltControlsOverlay(
                mode = controlMode,
                scaleFactor = profile.controlScale.toFloat(),
                opacity = profile.controlOpacity.toFloat(),
                snap = snap,
                onSteerChange = { sim.inputSteer = it },
                onBrakeChange = { sim.inputBrake = it },
                onDriftTap = { sim.onDriftPressed() },
                onNitroChange = { sim.inputNitro = it },
                onNitroTap = { sim.onNitroPressed() },
                onShieldTap = { sim.activateShield() },
                onCameraTap = {
                    cameraMode = CameraMode.entries[(cameraMode.ordinal + 1) % CameraMode.entries.size]
                },
                onTouchDriveShift = { sim.shiftTouchDriveLane(it) },
                modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
            )
        }

        // 3. 3-2-1-GO Arabic Countdown
        AnimatedVisibility(
            visible = snap.phase == RacePhase.COUNTDOWN,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            val countNum = snap.countdownSec.toInt().coerceAtLeast(0)
            Text(
                text = if (countNum > 0) countNum.toString() else "انطلق!",
                fontFamily = if (countNum > 0) OrbitronFontFamily else CairoFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 84.sp,
                color = if (countNum > 0) NeonCyan else VictoryGold
            )
        }

        // 4. Photo Mode Controls
        if (snap.phase == RacePhase.PHOTO_MODE) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(16.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xDD0A101E))
                    .border(1.dp, VictoryGold, RoundedCornerShape(18.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(selected = photoFilter == Color.Transparent, onClick = { photoFilter = Color.Transparent }, label = { Text("طبيعي", fontFamily = CairoFontFamily, fontSize = 11.sp) })
                FilterChip(selected = photoFilter == Color(0xFF00E5FF), onClick = { photoFilter = Color(0xFF00E5FF) }, label = { Text("نيون", fontFamily = CairoFontFamily, fontSize = 11.sp) })
                FilterChip(selected = photoFilter == Color(0xFFFF7A00), onClick = { photoFilter = Color(0xFFFF7A00) }, label = { Text("ذهبي", fontFamily = CairoFontFamily, fontSize = 11.sp) })
                Button(
                    onClick = { sim.phase = RacePhase.RACING },
                    colors = ButtonDefaults.buttonColors(containerColor = VictoryGold, contentColor = ObsidianBg),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("عودة للسباق", fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }

        // 5. Pause Menu Overlay
        if (snap.phase == RacePhase.PAUSED) {
            Box(
                modifier = Modifier.fillMaxSize().background(Color(0xBB050810)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xEE10172A))
                        .border(1.5.dp, ShockMagenta, RoundedCornerShape(24.dp))
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("تم الإيقاف المؤقت", fontFamily = CairoFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, color = Color.White)
                    Button(
                        onClick = { sim.phase = RacePhase.RACING },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianBg),
                        modifier = Modifier.width(210.dp).height(48.dp).testTag("resume_race_button")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("استكمال السباق", fontFamily = CairoFontFamily, fontWeight = FontWeight.ExtraBold)
                    }
                    Button(
                        onClick = {
                            sim.instantReset()
                            sim.phase = RacePhase.RACING
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NitroAmber, contentColor = ObsidianBg),
                        modifier = Modifier.width(210.dp).height(48.dp)
                    ) {
                        Icon(Icons.Filled.Replay, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("إعادة تموضع السيارة", fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onExitRace,
                        colors = ButtonDefaults.buttonColors(containerColor = RaceCrimson, contentColor = Color.White),
                        modifier = Modifier.width(210.dp).height(48.dp).testTag("exit_race_button")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("الخروج للقائمة", fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 6. Cinematic Finish Screen with Fireworks & Telemetry Breakdown
        if (snap.phase == RacePhase.FINISHED) {
            Box(
                modifier = Modifier.fillMaxSize().background(Color(0x99060912)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .padding(24.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(Color(0xE80D1426))
                        .border(2.dp, if (snap.position == 1) VictoryGold else NeonCyan, RoundedCornerShape(26.dp))
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = if (snap.position == 1) VictoryGold else NeonCyan,
                        modifier = Modifier.size(52.dp)
                    )
                    Text(
                        text = if (snap.eliminated) "تم إقصاؤك!" else if (snap.position == 1) "بطل المركز الأول!" else "المركز ${snap.position} من ${snap.totalRacers}",
                        fontFamily = CairoFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 24.sp,
                        color = if (snap.position == 1) VictoryGold else Color.White
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        FinishStat("أعلى سرعة", "${snap.topSpeedKmh} KM/H", NeonCyan)
                        FinishStat("التحطيم", "${snap.takedowns}", RaceCrimson)
                        FinishStat("الدريفت", "${snap.totalDriftMeters}m", NitroAmber)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        FinishStat("زمن الطيران", "${snap.airTimeMs / 1000f}ث", ShockMagenta)
                        FinishStat("المكافأة", "+%,d".format(snap.coinsReward), VictoryGold)
                    }
                    Spacer(Modifier.height(6.dp))
                    Button(
                        onClick = onExitRace,
                        colors = ButtonDefaults.buttonColors(containerColor = VictoryGold, contentColor = ObsidianBg),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("finish_continue_button")
                    ) {
                        Text("استلام المكافآت والعودة", fontFamily = CairoFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun FinishStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, fontFamily = CairoFontFamily, fontSize = 11.sp, color = TextSecondary)
        Text(value, fontFamily = OrbitronFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = color)
    }
}
