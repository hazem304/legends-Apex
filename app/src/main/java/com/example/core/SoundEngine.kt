package com.example.core

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import com.example.data.models.ExhaustTone
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

/**
 * Real-time procedural motorsport audio engine + Arabic voice callouts + haptics.
 * Synthesizes V8/V10/V12/Electric engine notes, exhaust backfire pops, drift screech,
 * nitro roar, takedown crunch, police siren, and electronic pulse music without external MP3 assets.
 */
class SoundEngine(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var audioJob: Job? = null
    private var audioTrack: AudioTrack? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    @Volatile var soundEnabled: Boolean = true
    @Volatile var musicEnabled: Boolean = true
    @Volatile var hapticsEnabled: Boolean = true
    @Volatile var active: Boolean = false

    @Volatile var rpmRatio: Float = 0.2f
    @Volatile var speedRatio: Float = 0f
    @Volatile var drifting: Boolean = false
    @Volatile var nitroStage: Int = 0
    @Volatile var sirenLevel: Int = 0
    @Volatile var exhaustTone: ExhaustTone = ExhaustTone.V8_MUSCLE

    @Volatile private var backfireTimer = 0f
    @Volatile private var impactTimer = 0f
    @Volatile private var clickTimer = 0f

    init {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val result = tts?.setLanguage(Locale("ar"))
                    ttsReady = result != TextToSpeech.LANG_MISSING_DATA &&
                        result != TextToSpeech.LANG_NOT_SUPPORTED
                    tts?.setSpeechRate(1.12f)
                    tts?.setPitch(0.95f)
                }
            }
        } catch (_: Exception) {
            ttsReady = false
        }
    }

    fun startEngineLoop() {
        if (audioJob?.isActive == true) return
        active = true
        audioJob = scope.launch {
            val sampleRate = 22050
            val chunkSize = 512
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(chunkSize * 4)

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(sampleRate)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            audioTrack = track
            track.play()

            val buffer = ShortArray(chunkSize)
            var phase1 = 0.0
            var phase2 = 0.0
            var phaseSiren = 0.0
            var phaseMusic = 0.0
            var beatTimer = 0.0
            var noiseSeed = 123456789

            while (isActive && active) {
                val doSound = soundEnabled
                val doMusic = musicEnabled
                if (!doSound && !doMusic) {
                    buffer.fill(0)
                    track.write(buffer, 0, chunkSize)
                    Thread.sleep(20)
                    continue
                }

                val rpm = rpmRatio.coerceIn(0.12f, 1.0f)
                val baseFreq = when (exhaustTone) {
                    ExhaustTone.V8_MUSCLE -> 52.0 + rpm * 155.0
                    ExhaustTone.V10_SCREAMER -> 74.0 + rpm * 240.0
                    ExhaustTone.V12_SYMPHONY -> 88.0 + rpm * 290.0
                    ExhaustTone.ELECTRIC_HYPER -> 190.0 + rpm * 680.0
                }
                val dt = 1.0 / sampleRate
                var bf = backfireTimer
                var imp = impactTimer
                var clk = clickTimer
                val nStage = nitroStage
                val drft = drifting
                val siren = sirenLevel

                for (i in 0 until chunkSize) {
                    var sample = 0.0
                    noiseSeed = noiseSeed * 1664525 + 1013904223
                    val white = ((noiseSeed ushr 16) and 0x7FFF) / 16384.0 - 1.0

                    if (doSound) {
                        phase1 += 2.0 * PI * baseFreq * dt
                        phase2 += 2.0 * PI * (baseFreq * 1.503) * dt
                        if (phase1 > 2.0 * PI) phase1 -= 2.0 * PI
                        if (phase2 > 2.0 * PI) phase2 -= 2.0 * PI

                        val engineWave = when (exhaustTone) {
                            ExhaustTone.V8_MUSCLE ->
                                sin(phase1) * 0.55 + sin(phase1 * 2.0) * 0.32 + sin(phase2) * 0.28 + white * 0.05
                            ExhaustTone.V10_SCREAMER ->
                                sin(phase1) * 0.45 + sin(phase1 * 2.0) * 0.35 + sin(phase1 * 3.0) * 0.22 + sin(phase2) * 0.25
                            ExhaustTone.V12_SYMPHONY ->
                                sin(phase1) * 0.42 + sin(phase1 * 2.0) * 0.34 + sin(phase1 * 4.0) * 0.24 + sin(phase2 * 2.0) * 0.16
                            ExhaustTone.ELECTRIC_HYPER ->
                                sin(phase1) * 0.48 + sin(phase1 * 2.0) * 0.24 + sin(phase2 * 1.02) * 0.20
                        }
                        sample += engineWave * (0.14 + rpm * 0.16)

                        if (nStage > 0) {
                            val jetGain = 0.09 + nStage * 0.035
                            sample += (white * 0.72 + sin(phase1 * 0.5) * 0.28) * jetGain
                        }

                        if (drft) {
                            val screech = sin(phase2 * 9.5) * 0.4 + white * 0.6
                            sample += screech * 0.085
                        }

                        if (siren > 0) {
                            val sirenFreq = 720.0 + sin(beatTimer * 5.2) * 240.0
                            phaseSiren += 2.0 * PI * sirenFreq * dt
                            sample += sin(phaseSiren) * (0.045 + siren * 0.008)
                        }

                        if (bf > 0f) {
                            sample += white * (bf * 0.95)
                            bf = (bf - dt.toFloat() * 7.5f).coerceAtLeast(0f)
                        }
                        if (imp > 0f) {
                            sample += (white * 0.8 + sin(phase1 * 0.4) * 0.6) * (imp * 0.85)
                            imp = (imp - dt.toFloat() * 4.0f).coerceAtLeast(0f)
                        }
                        if (clk > 0f) {
                            sample += sin(phase2 * 12.0) * clk * 0.35
                            clk = (clk - dt.toFloat() * 28f).coerceAtLeast(0f)
                        }
                    }

                    if (doMusic && speedRatio > 0.02f) {
                        beatTimer += dt
                        val beatPos = (beatTimer * 2.25) % 1.0
                        val kickEnv = if (beatPos < 0.22) (1.0 - beatPos / 0.22) else 0.0
                        val kickFreq = 48.0 + kickEnv * 115.0
                        phaseMusic += 2.0 * PI * kickFreq * dt
                        val bassNote = if (((beatTimer * 0.56).toInt() % 2) == 0) 55.0 else 65.41
                        sample += sin(phaseMusic) * kickEnv * 0.14 +
                            sin(beatTimer * 2.0 * PI * bassNote) * 0.06
                    } else {
                        beatTimer += dt
                    }

                    val clamped = sample.coerceIn(-0.92, 0.92)
                    buffer[i] = (clamped * 32767.0).toInt().toShort()
                }
                backfireTimer = bf
                impactTimer = imp
                clickTimer = clk
                track.write(buffer, 0, chunkSize)
            }

            try {
                track.stop()
                track.release()
            } catch (_: Exception) {
            }
            audioTrack = null
        }
    }

    fun stopEngineLoop() {
        active = false
        audioJob?.cancel()
        audioJob = null
    }

    fun triggerBackfire() {
        backfireTimer = 0.65f
        vibrate(18L)
    }

    fun triggerImpact(heavy: Boolean = false) {
        impactTimer = if (heavy) 0.95f else 0.55f
        vibrate(if (heavy) 75L else 32L)
    }

    fun triggerClick() {
        clickTimer = 0.45f
        vibrate(12L)
    }

    fun previewExhaust(tone: ExhaustTone) {
        exhaustTone = tone
        if (audioJob?.isActive != true) {
            startEngineLoop()
        }
        scope.launch {
            rpmRatio = 0.92f
            triggerBackfire()
            Thread.sleep(360)
            rpmRatio = 0.52f
            Thread.sleep(260)
            rpmRatio = 0.98f
            triggerBackfire()
            Thread.sleep(420)
            rpmRatio = 0.25f
        }
    }

    fun speakArabicCallout(text: String) {
        if (!soundEnabled || !ttsReady) return
        try {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "apex_${System.currentTimeMillis()}")
        } catch (_: Exception) {
        }
    }

    fun vibrate(durationMs: Long) {
        if (!hapticsEnabled) return
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(
                    VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(durationMs)
            }
        } catch (_: Exception) {
        }
    }

    fun release() {
        stopEngineLoop()
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        }
    }
}
