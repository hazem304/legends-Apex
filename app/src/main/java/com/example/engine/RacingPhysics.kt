package com.example.engine

import com.example.data.models.EventMode
import com.example.data.models.HypercarCatalog
import com.example.data.models.HypercarSpec
import com.example.data.models.OwnedCar
import com.example.data.models.TrackSpec
import com.example.data.models.WeatherType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

enum class NitroState(val stageInt: Int) {
    NONE(0),
    BLUE(1),
    AMBER(2),
    PERFECT(3),
    SHOCKWAVE(4)
}

enum class ParticleKind {
    SPARK, SMOKE, SPRAY, FLAME, DEBRIS, FIREWORK, SNOW, RAIN, WIND_STREAK, SHOCK_RING
}

class PoolParticle {
    var active = false
    var kind = ParticleKind.SPARK
    var x = 0f
    var y = 0f
    var z = 0f
    var vx = 0f
    var vy = 0f
    var vz = 0f
    var life = 0f
    var maxLife = 1f
    var size = 4f
    var colorArgb = 0xFFFFFFFF.toInt()
}

class SkidMark {
    var active = false
    var trackZ = 0f
    var lateralX = 0f
    var width = 0.2f
    var alpha = 0.6f
}

enum class PropKind {
    BARREL_RAMP, FLAT_SPIN_RAMP, DRIFT_GATE, SMASH_BARRIER, SMASH_CONE, SPIKE_STRIP, NITRO_BOTTLE, SHORTCUT_ARCH
}

data class RoadProp(
    val id: Int,
    var z: Float,
    var lateralX: Float, // -1.1 .. 1.1
    val kind: PropKind,
    var smashed: Boolean = false
)

data class RivalCar(
    val id: Int,
    val spec: HypercarSpec,
    val nameLabel: String,
    var z: Float,
    var lateralX: Float,
    var targetLane: Float,
    var speedMs: Float,
    val baseSpeedFactor: Float,
    val isPolice: Boolean = false,
    val isTraffic: Boolean = false,
    val isGhost: Boolean = false,
    var wreckedTimer: Float = 0f,
    var spinAngle: Float = 0f,
    var wheelRot: Float = 0f,
    var rank: Int = 2,
    var brakeGlow: Float = 0f,
    var driftBias: Float = 0f
)

data class RoadSegment(
    val index: Int,
    val curve: Float,
    val hill: Float,
    val isTunnel: Boolean,
    val hasBridgeArch: Boolean
)

data class ActionPopup(
    val text: String,
    val subText: String,
    val colorArgb: Long,
    var remainingSec: Float = 1.6f
)

data class LiveChallenge(
    val id: String,
    val arabicTitle: String,
    val target: Int,
    var progress: Int = 0,
    var completed: Boolean = false
)

data class RaceSnapshot(
    val phase: RacePhase,
    val countdownSec: Float,
    val progressPct: Int,
    val lap: Int,
    val totalLaps: Int,
    val position: Int,
    val totalRacers: Int,
    val speedKmh: Int,
    val rpmRatio: Float,
    val rpmDisplay: Int,
    val gear: Int,
    val nitroPct: Float,
    val nitroState: NitroState,
    val shieldPct: Float,
    val shieldActive: Boolean,
    val drifting: Boolean,
    val currentDriftMeters: Int,
    val totalDriftMeters: Int,
    val driftPointsTotal: Int,
    val elapsedMs: Long,
    val takedowns: Int,
    val airTimeMs: Long,
    val topSpeedKmh: Int,
    val heatLevel: Int,
    val slipstreaming: Boolean,
    val tireTempRatio: Float,
    val infectedActive: Boolean,
    val infectedTimerSec: Float,
    val eliminationTimerSec: Float,
    val eliminated: Boolean,
    val popups: List<ActionPopup>,
    val challenges: List<LiveChallenge>,
    val cameraDutchDeg: Float,
    val fovBoost: Float,
    val slowMoActive: Boolean,
    val playerRankLabel: String,
    val backfireFlash: Float,
    val speedLinesAlpha: Float,
    val coinsReward: Long,
    val isPerfectNitroWindow: Boolean,
    val ghostDeltaMeters: Int,
    val touchDriveLane: Int
)

enum class RacePhase {
    COUNTDOWN, RACING, PAUSED, PHOTO_MODE, FINISHED
}

class RacingSimulation(
    val track: TrackSpec,
    val eventMode: EventMode,
    val playerSpec: HypercarSpec,
    val ownedCar: OwnedCar?,
    val ghostTimeMs: Long?
) {
    val totalDistance: Float = track.lengthMeters * track.totalLaps
    val segmentLength = 25f
    val segments: List<RoadSegment> = buildTrackSegments(track)

    // Object pools for zero-GC 60 FPS particles & skidmarks
    val particles = Array(260) { PoolParticle() }
    val skidMarks = Array(140) { SkidMark() }
    private var nextParticleIdx = 0
    private var nextSkidIdx = 0

    // World entities
    val rivals = mutableListOf<RivalCar>()
    val props = mutableListOf<RoadProp>()

    // Player physical state
    var phase: RacePhase = RacePhase.COUNTDOWN
    var countdownSec: Float = 3.2f
    var playerZ: Float = 0f
    var playerX: Float = 0f // -1.0 .. 1.0 road width
    var playerVx: Float = 0f
    var playerSpeedMs: Float = 0f
    var playerY: Float = 0f // jump height
    var playerVy: Float = 0f
    var playerPitch: Float = 0f // weight transfer nose dive (-) / squat (+)
    var playerRoll: Float = 0f // body roll in turns
    var barrelRollDeg: Float = 0f
    var barrelRollRate: Float = 0f
    var flatSpinDeg: Float = 0f
    var flatSpinRate: Float = 0f
    var wheelRotation: Float = 0f
    var steeringVisual: Float = 0f
    var brakeGlow: Float = 0f
    var backfireFlash: Float = 0f
    var aeroSpoilerLift: Float = 0f

    // Nitro, Drift & Action state
    var nitro: Float = 62f // 0..100
    var nitroState: NitroState = NitroState.NONE
    var nitroHoldTimer: Float = 0f
    var perfectWindowTimer: Float = 0f
    var shieldCharge: Float = 45f
    var shieldTimer: Float = 0f
    var drifting: Boolean = false
    var currentDriftMeters: Float = 0f
    var currentDriftScore: Int = 0
    var totalDriftMeters: Float = 0f
    var driftPointsTotal: Int = 0
    var airTimeMs: Long = 0L
    var topSpeedKmh: Int = 0
    var takedowns: Int = 0
    var slipstreamFactor: Float = 0f
    var tireTemp: Float = 0.35f // 0..1
    var heatLevel: Int = if (eventMode == EventMode.HOT_PURSUIT) 2 else 0
    var infectedActive: Boolean = (eventMode == EventMode.INFECTED)
    var infectedTimer: Float = 18f
    var eliminationTimer: Float = 20f
    var eliminated: Boolean = false
    var elapsedSec: Float = 0f
    var leadSec: Float = 0f
    var slowMoTimer: Float = 0f
    var screenShake: Float = 0f
    var sonicRingTimer: Float = 0f
    var finishOrbitAngle: Float = 0f
    var touchDriveLane: Int = 0 // -1 left, 0 center, 1 right

    private var gear: Int = 1
    private var lastGear: Int = 1
    private var rpmRatio: Float = 0.2f
    private var lastNitroTapMs: Long = 0L
    private var lastDriftTapMs: Long = 0L
    private var coinsReward: Long = 0L
    private var weatherSpawnAcc: Float = 0f
    private var challengeTickTimer: Float = 0f
    private var ghostSpeedMs: Float = 86f
    private var ghostZ: Float = 0f

    val popups = mutableListOf<ActionPopup>()
    val challenges = mutableListOf(
        LiveChallenge("takedown", "نفّذ تحطيم خصمين (Takedown)", 2),
        LiveChallenge("drift", "انزلاق لمسافة 300 متر", 300),
        LiveChallenge("lead", "تصدر السباق 10 ثوانٍ", 10)
    )

    // Input flags
    var inputSteer: Float = 0f // -1..1
    var inputBrake: Boolean = false
    var inputNitro: Boolean = false
    var touchDriveEnabled: Boolean = false

    // Callbacks for SoundEngine
    var onBackfire: (() -> Unit)? = null
    var onImpact: ((heavy: Boolean) -> Unit)? = null
    var onCallout: ((String) -> Unit)? = null

    private val maxBaseSpeedMs: Float =
        (playerSpec.effectiveTopSpeed(ownedCar).coerceIn(260, 560) / 3.6f)
    private val accelPower: Float =
        21f + playerSpec.effectiveAccelScore(ownedCar) * 0.22f
    private val handlingStat: Float =
        playerSpec.effectiveHandling(ownedCar) / 100f
    private val nitroStat: Float =
        playerSpec.effectiveNitro(ownedCar) / 100f

    init {
        if (ghostTimeMs != null && ghostTimeMs > 5000L) {
            ghostSpeedMs = totalDistance / (ghostTimeMs / 1000f)
        }
        spawnEntities()
    }

    private fun buildTrackSegments(spec: TrackSpec): List<RoadSegment> {
        val count = (totalDistance / segmentLength).toInt() + 120
        val seed = spec.id.hashCode()
        return List(count) { i ->
            val t = i * 0.055f + (seed % 7)
            val curve = when {
                i < 16 -> 0f
                i % 75 in 24..54 -> sin(t * 1.15f) * 0.85f
                i % 110 in 70..96 -> -sin(t * 0.85f) * 1.05f
                else -> sin(t * 0.45f) * 0.25f
            }
            val hill = sin(i * 0.042f) * 0.6f + sin(i * 0.017f) * 0.4f
            val isTunnel = spec.hasTunnels && (i % 140 in 48..76)
            val hasBridge = i % 95 == 20
            RoadSegment(i, curve, hill, isTunnel, hasBridge)
        }
    }

    private fun spawnEntities() {
        rivals.clear()
        props.clear()

        val rivalPool = HypercarCatalog.allCars.filter { it.id != playerSpec.id }.shuffled(Random(42))
        val lanes = listOf(-0.68f, -0.22f, 0.22f, 0.68f)

        // 7 competitive racers
        val racerCount = if (eventMode == EventMode.TIME_ATTACK) 1 else 7
        for (i in 0 until racerCount) {
            val spec = rivalPool[i % rivalPool.size]
            val isGhost = (eventMode == EventMode.TIME_ATTACK)
            rivals.add(
                RivalCar(
                    id = i + 1,
                    spec = spec,
                    nameLabel = if (isGhost) "شبحك القياسي" else spec.manufacturer,
                    z = 38f + i * 24f,
                    lateralX = lanes[i % lanes.size],
                    targetLane = lanes[i % lanes.size],
                    speedMs = maxBaseSpeedMs * (0.76f + i * 0.025f),
                    baseSpeedFactor = 0.72f + (i / 7f) * 0.24f,
                    isGhost = isGhost
                )
            )
        }

        // Police interceptors in Hot Pursuit or high progress
        if (eventMode == EventMode.HOT_PURSUIT) {
            for (p in 0 until 3) {
                rivals.add(
                    RivalCar(
                        id = 50 + p,
                        spec = HypercarCatalog.byId("corvette_z06"),
                        nameLabel = "دورية شرطة",
                        z = 90f + p * 210f,
                        lateralX = if (p % 2 == 0) -0.55f else 0.55f,
                        targetLane = if (p % 2 == 0) -0.55f else 0.55f,
                        speedMs = maxBaseSpeedMs * 0.88f,
                        baseSpeedFactor = 0.88f,
                        isPolice = true
                    )
                )
            }
        }

        // Traffic & interactive props across track
        var zCursor = 160f
        var propId = 1
        while (zCursor < totalDistance - 150f) {
            val mod = propId % 9
            when {
                mod == 0 && track.hasStuntRamps -> {
                    props.add(RoadProp(propId, zCursor, -0.42f, PropKind.BARREL_RAMP))
                }
                mod == 3 && track.hasStuntRamps -> {
                    props.add(RoadProp(propId, zCursor, 0.35f, PropKind.FLAT_SPIN_RAMP))
                }
                mod == 5 || (eventMode == EventMode.GATE_DRIFT && mod % 2 == 1) -> {
                    props.add(RoadProp(propId, zCursor, ((propId % 3) - 1) * 0.52f, PropKind.DRIFT_GATE))
                }
                mod == 2 -> {
                    props.add(RoadProp(propId, zCursor, ((propId % 3) - 1) * 0.55f, PropKind.NITRO_BOTTLE))
                }
                mod == 4 -> {
                    props.add(RoadProp(propId, zCursor, ((propId % 5) - 2) * 0.38f, PropKind.SMASH_BARRIER))
                    props.add(RoadProp(propId + 500, zCursor + 8f, ((propId % 3) - 1) * 0.65f, PropKind.SMASH_CONE))
                }
                mod == 6 && eventMode == EventMode.HOT_PURSUIT -> {
                    props.add(RoadProp(propId, zCursor, ((propId % 2) * 2 - 1) * 0.42f, PropKind.SPIKE_STRIP))
                }
                mod == 7 -> {
                    props.add(RoadProp(propId, zCursor, 0f, PropKind.SHORTCUT_ARCH))
                }
            }
            zCursor += 145f
            propId++
        }
    }

    fun segmentAt(worldZ: Float): RoadSegment {
        val idx = (worldZ / segmentLength).toInt().coerceIn(0, segments.lastIndex)
        return segments[idx]
    }

    fun onNitroPressed() {
        val now = System.currentTimeMillis()
        val isDoubleTap = (now - lastNitroTapMs) < 340L
        lastNitroTapMs = now

        if (phase != RacePhase.RACING) return
        if (nitro >= 98f && isDoubleTap) {
            nitroState = NitroState.SHOCKWAVE
            sonicRingTimer = 0.7f
            screenShake = 0.85f
            pushPopup("موجة الصدمة!", "SHOCKWAVE", 0xFFE040FB)
            onCallout?.invoke("موجة الصدمة!")
            triggerShockwaveBlast()
            onBackfire?.invoke()
            return
        }
        if (nitro >= 12f) {
            if (perfectWindowTimer > 0f) {
                nitroState = NitroState.PERFECT
                perfectWindowTimer = 0f
                sonicRingTimer = 0.45f
                pushPopup("نيترو مثالي!", "PERFECT NITRO", 0xFFFF1744)
                onBackfire?.invoke()
            } else if (nitroState == NitroState.NONE) {
                nitroState = NitroState.BLUE
                nitroHoldTimer = 0f
            } else if (nitroState == NitroState.BLUE) {
                nitroState = NitroState.AMBER
                onBackfire?.invoke()
            }
        }
    }

    fun onDriftPressed() {
        val now = System.currentTimeMillis()
        val isDoubleTap = (now - lastDriftTapMs) < 320L
        lastDriftTapMs = now

        if (phase == RacePhase.RACING && isDoubleTap && playerSpeedMs > 28f && flatSpinRate <= 1f) {
            flatSpinRate = 720f
            nitro = (nitro + 14f).coerceAtMost(100f)
            driftPointsTotal += 180
            pushPopup("دوران 360°!", "FLAT SPIN +180", 0xFF00E5FF)
            onBackfire?.invoke()
        }
    }

    fun activateShield() {
        if (shieldCharge >= 100f && phase == RacePhase.RACING) {
            shieldCharge = 0f
            shieldTimer = 6.5f
            pushPopup("درع EMP مفعّل!", "SHIELD ACTIVE", 0xFF00E5FF)
            onCallout?.invoke("الدرع مفعل")
            triggerShockwaveBlast(radiusZ = 22f, damageRivals = true)
        }
    }

    fun instantReset() {
        playerX = 0f
        playerVx = 0f
        playerY = 0f
        playerVy = 0f
        barrelRollDeg = 0f
        barrelRollRate = 0f
        flatSpinDeg = 0f
        flatSpinRate = 0f
        playerSpeedMs = maxOf(playerSpeedMs, 26f)
        pushPopup("إعادة تموضع", "INSTANT RESET", 0xFF00E5FF)
    }

    fun shiftTouchDriveLane(delta: Int) {
        touchDriveLane = (touchDriveLane + delta).coerceIn(-1, 1)
    }

    private fun triggerShockwaveBlast(radiusZ: Float = 30f, damageRivals: Boolean = true) {
        for (i in 0 until 24) {
            val angle = (i / 24f) * (2f * PI.toFloat())
            spawnParticle(
                kind = ParticleKind.SHOCK_RING,
                x = playerX,
                y = playerY + 0.4f,
                z = playerZ + 2f,
                vx = kotlin.math.cos(angle) * 2.2f,
                vy = kotlin.math.sin(angle) * 0.9f,
                vz = 4f,
                life = 0.55f,
                size = 8f,
                color = 0xFFE040FB.toInt()
            )
        }
        if (damageRivals) {
            rivals.forEach { r ->
                if (r.wreckedTimer <= 0f && !r.isGhost && abs(r.z - playerZ) < radiusZ && abs(r.lateralX - playerX) < 1.1f) {
                    performTakedown(r, "SHOCKWAVE TAKEDOWN")
                }
            }
        }
    }

    private fun performTakedown(r: RivalCar, label: String) {
        r.wreckedTimer = 2.6f
        r.spinAngle = 720f
        takedowns++
        slowMoTimer = 0.28f
        screenShake = 1.0f
        nitro = (nitro + 34f).coerceAtMost(100f)
        shieldCharge = (shieldCharge + 28f).coerceAtMost(100f)
        driftPointsTotal += 450
        updateChallenge("takedown", takedowns)
        pushPopup("تحطيم وحشي!", label, 0xFFFF1744)
        onImpact?.invoke(true)
        onCallout?.invoke("تحطيم خصم!")

        repeat(28) {
            spawnParticle(
                kind = if (it % 3 == 0) ParticleKind.DEBRIS else ParticleKind.SPARK,
                x = r.lateralX,
                y = 0.4f,
                z = r.z,
                vx = (Random.nextFloat() - 0.5f) * 3.8f,
                vy = 1.5f + Random.nextFloat() * 3.2f,
                vz = (Random.nextFloat() - 0.5f) * 18f,
                life = 0.6f + Random.nextFloat() * 0.5f,
                size = if (it % 3 == 0) 9f else 4.5f,
                color = if (it % 2 == 0) 0xFFFFAB00.toInt() else 0xFFFF3D00.toInt()
            )
        }
    }

    private fun pushPopup(title: String, sub: String, colorArgb: Long) {
        popups.add(0, ActionPopup(title, sub, colorArgb, 1.65f))
        if (popups.size > 3) popups.removeAt(popups.lastIndex)
    }

    private fun updateChallenge(id: String, value: Int) {
        challenges.firstOrNull { it.id == id }?.let { c ->
            c.progress = value.coerceAtMost(c.target)
            if (!c.completed && c.progress >= c.target) {
                c.completed = true
                coinsReward += 2500L
                pushPopup("تحدي مكتمل! +2500", c.arabicTitle, 0xFFFFD600)
            }
        }
    }

    fun step(rawDt: Float) {
        val clampedDt = rawDt.coerceIn(0.001f, 0.05f)
        if (phase == RacePhase.PAUSED || phase == RacePhase.PHOTO_MODE) return

        // Update popups
        val it = popups.iterator()
        while (it.hasNext()) {
            val p = it.next()
            p.remainingSec -= clampedDt
            if (p.remainingSec <= 0f) it.remove()
        }

        if (phase == RacePhase.COUNTDOWN) {
            val prev = countdownSec.toInt()
            countdownSec -= clampedDt
            val curr = countdownSec.toInt()
            if (prev != curr && curr == 0) {
                onCallout?.invoke("انطلق!")
            }
            if (countdownSec <= 0f) {
                phase = RacePhase.RACING
                playerSpeedMs = 12f
                onBackfire?.invoke()
            }
            return
        }

        if (phase == RacePhase.FINISHED) {
            finishOrbitAngle += clampedDt * 0.7f
            playerSpeedMs = (playerSpeedMs * (1f - clampedDt * 0.8f)).coerceAtLeast(18f)
            playerZ += playerSpeedMs * clampedDt
            wheelRotation += playerSpeedMs * clampedDt * 0.9f
            updateParticles(clampedDt)
            if (Random.nextFloat() < 0.14f) {
                val fxColor = listOf(0xFF00E5FF, 0xFFFFD600, 0xFFFF1744, 0xFFE040FB).random()
                val bx = (Random.nextFloat() - 0.5f) * 1.4f
                val by = 0.8f + Random.nextFloat() * 0.6f
                repeat(12) {
                    val ang = Random.nextFloat() * 2f * PI.toFloat()
                    spawnParticle(
                        ParticleKind.FIREWORK, bx, by, playerZ + 75f,
                        kotlin.math.cos(ang) * 1.5f, kotlin.math.sin(ang) * 1.4f, 0f,
                        0.9f, 5f, fxColor.toInt()
                    )
                }
            }
            return
        }

        // Apply 0.3s cinematic impact slow-mo on takedown
        val timeScale = if (slowMoTimer > 0f) {
            slowMoTimer = (slowMoTimer - clampedDt).coerceAtLeast(0f)
            0.34f
        } else 1.0f
        val dt = clampedDt * timeScale

        elapsedSec += clampedDt
        if (backfireFlash > 0f) backfireFlash = (backfireFlash - clampedDt * 5f).coerceAtLeast(0f)
        if (screenShake > 0f) screenShake = (screenShake - clampedDt * 2.8f).coerceAtLeast(0f)
        if (sonicRingTimer > 0f) sonicRingTimer = (sonicRingTimer - clampedDt).coerceAtLeast(0f)
        if (shieldTimer > 0f) shieldTimer = (shieldTimer - clampedDt).coerceAtLeast(0f)

        val seg = segmentAt(playerZ)
        val weatherGrip = track.weather.gripMultiplier
        val offRoad = abs(playerX) > 0.96f
        val surfaceGrip = (if (offRoad) 0.68f else weatherGrip) * (0.92f + tireTemp * 0.14f)

        // Steering input (TouchDrive or manual)
        val steerTarget = if (touchDriveEnabled) {
            val targetX = touchDriveLane * 0.56f
            ((targetX - playerX) * 2.6f).coerceIn(-1f, 1f)
        } else {
            inputSteer
        }
        steeringVisual += (steerTarget - steeringVisual) * (dt * 12f).coerceAtMost(1f)

        // Nitro logic (3 stages + Perfect + Shockwave)
        val infiniteNitro = (eventMode == EventMode.INFECTED && infectedActive)
        if (inputNitro && (nitro > 1f || infiniteNitro) && nitroState != NitroState.SHOCKWAVE && nitroState != NitroState.PERFECT) {
            nitroHoldTimer += dt
            if (nitroHoldTimer > 0.5f && nitroState == NitroState.BLUE) {
                nitroState = NitroState.AMBER
                perfectWindowTimer = 0.55f
            } else if (nitroState == NitroState.NONE) {
                nitroState = NitroState.BLUE
            }
        } else if (!inputNitro && nitroState != NitroState.SHOCKWAVE && nitroState != NitroState.PERFECT) {
            nitroState = NitroState.NONE
            nitroHoldTimer = 0f
        }
        if (perfectWindowTimer > 0f) perfectWindowTimer = (perfectWindowTimer - dt).coerceAtLeast(0f)

        val nitroMult = when (nitroState) {
            NitroState.NONE -> 1.0f
            NitroState.BLUE -> 1.18f + nitroStat * 0.08f
            NitroState.AMBER -> 1.25f + nitroStat * 0.10f
            NitroState.PERFECT -> 1.32f + nitroStat * 0.12f
            NitroState.SHOCKWAVE -> 1.44f + nitroStat * 0.14f
        }
        val drainRate = when (nitroState) {
            NitroState.NONE -> 0f
            NitroState.BLUE -> 16f
            NitroState.AMBER -> 21f
            NitroState.PERFECT -> 15f
            NitroState.SHOCKWAVE -> 28f
        }
        if (nitroState != NitroState.NONE) {
            if (!infiniteNitro) {
                nitro = (nitro - drainRate * dt).coerceAtLeast(0f)
                if (nitro <= 0.1f) nitroState = NitroState.NONE
            }
            if (Random.nextFloat() < 0.85f) {
                val fColor = when (nitroState) {
                    NitroState.BLUE -> 0xFF00E5FF
                    NitroState.AMBER -> 0xFFFFEA00
                    NitroState.PERFECT -> 0xFFFF1744
                    else -> 0xFFE040FB
                }
                spawnParticle(
                    ParticleKind.FLAME, playerX + (Random.nextFloat() - 0.5f) * 0.12f,
                    playerY + 0.1f, playerZ - 1.2f,
                    (Random.nextFloat() - 0.5f) * 0.3f, 0.1f, -6f,
                    0.18f, 10f, fColor.toInt()
                )
            }
        }

        // Slipstream detection
        val draftTarget = rivals.firstOrNull { r ->
            r.wreckedTimer <= 0f && !r.isTraffic &&
                (r.z - playerZ) in 10f..58f &&
                abs(r.lateralX - playerX) < 0.28f
        }
        if (draftTarget != null && playerSpeedMs > 30f) {
            slipstreamFactor = (slipstreamFactor + dt * 0.7f).coerceAtMost(1f)
            if (Random.nextFloat() < 0.6f) {
                spawnParticle(
                    ParticleKind.WIND_STREAK, playerX + (Random.nextFloat() - 0.5f) * 0.5f,
                    0.35f, playerZ + 12f, 0f, 0f, -24f, 0.35f, 3f, 0xCCFFFFFF.toInt()
                )
            }
        } else {
            slipstreamFactor = (slipstreamFactor - dt * 0.9f).coerceAtLeast(0f)
        }

        // Speed & acceleration
        val driftActiveNow = (inputBrake || (abs(steerTarget) > 0.72f && abs(seg.curve) > 0.35f)) &&
            playerSpeedMs > 24f && playerY <= 0.15f
        if (drifting && !driftActiveNow && currentDriftMeters > 10f) {
            totalDriftMeters += currentDriftMeters
            driftPointsTotal += currentDriftScore
            nitro = (nitro + (currentDriftMeters * 0.16f).coerceAtMost(28f)).coerceAtMost(100f)
            shieldCharge = (shieldCharge + 10f).coerceAtMost(100f)
            pushPopup("دريفت مكتمل!", "DRIFT +$currentDriftScore", 0xFF00E5FF)
            updateChallenge("drift", totalDriftMeters.toInt())
            currentDriftMeters = 0f
            currentDriftScore = 0
        }
        drifting = driftActiveNow

        val targetMaxMs = maxBaseSpeedMs * nitroMult * (1f + slipstreamFactor * 0.10f) *
            (if (drifting) 0.91f else 1.0f) * (if (offRoad) 0.72f else 1.0f)

        val effectiveAccel = when {
            inputBrake && !drifting -> -accelPower * 1.45f
            nitroState != NitroState.NONE -> accelPower * 1.75f
            playerSpeedMs < targetMaxMs -> accelPower * (0.45f + 0.55f * surfaceGrip)
            else -> -12f
        }
        playerSpeedMs = (playerSpeedMs + effectiveAccel * dt).coerceIn(if (inputBrake) 0f else 14f, targetMaxMs)
        brakeGlow = if (inputBrake || drifting) (brakeGlow + dt * 5f).coerceAtMost(1f) else (brakeGlow - dt * 3f).coerceAtLeast(0f)

        // Active aero spoiler rises at high speed or braking
        val spoilerTarget = when {
            inputBrake -> 1.0f
            playerSpeedMs > 55f -> 0.65f
            else -> 0.18f
        }
        aeroSpoilerLift += (spoilerTarget - aeroSpoilerLift) * (dt * 8f).coerceAtMost(1f)

        // Lateral steering & centrifugal curve push
        val steerForce = steerTarget * (1.85f + handlingStat * 0.85f) * surfaceGrip * (if (drifting) 1.32f else 1f)
        val curvePush = -seg.curve * (playerSpeedMs / maxBaseSpeedMs) * 0.92f
        playerVx = steerForce + curvePush
        playerX = (playerX + playerVx * dt).coerceIn(-1.25f, 1.25f)

        // Weight transfer & body roll physics
        val targetPitch = when {
            nitroState != NitroState.NONE -> 0.75f
            inputBrake -> -0.85f
            else -> 0.08f
        }
        playerPitch += (targetPitch - playerPitch) * (dt * 10f).coerceAtMost(1f)
        val targetRoll = -steerTarget * (if (drifting) 1.0f else 0.55f) - seg.curve * 0.25f
        playerRoll += (targetRoll - playerRoll) * (dt * 9f).coerceAtMost(1f)

        // Drift accumulation, skidmarks & smoke
        if (drifting) {
            val dm = playerSpeedMs * dt * 0.45f
            currentDriftMeters += dm
            currentDriftScore += (dm * 4.5f).toInt().coerceAtLeast(1)
            nitro = (nitro + dt * 8.5f).coerceAtMost(100f)
            tireTemp = (tireTemp + dt * 0.22f).coerceAtMost(1f)
            if (Random.nextFloat() < 0.85f) {
                addSkidMark(playerZ, playerX - 0.11f)
                addSkidMark(playerZ, playerX + 0.11f)
                spawnParticle(
                    if (track.weather == WeatherType.RAIN_NEON) ParticleKind.SPRAY else ParticleKind.SMOKE,
                    playerX + (if (Random.nextBoolean()) -0.14f else 0.14f),
                    0.05f, playerZ - 0.5f,
                    (Random.nextFloat() - 0.5f) * 0.5f, 0.2f + Random.nextFloat() * 0.3f, -2f,
                    0.45f, 11f,
                    if (track.weather == WeatherType.RAIN_NEON) 0xAAB3E5FC.toInt() else 0x88E0D6C5.toInt()
                )
            }
        } else {
            tireTemp = (tireTemp - dt * 0.06f).coerceAtLeast(0.32f)
        }

        // Advance forward & jump/airborne physics
        playerZ += playerSpeedMs * dt
        wheelRotation += playerSpeedMs * dt * 1.1f

        if (playerY > 0f || playerVy > 0f) {
            airTimeMs += (dt * 1000f).toLong()
            playerY += playerVy * dt
            playerVy -= 14.5f * dt
            if (barrelRollRate > 0f) {
                barrelRollDeg += barrelRollRate * dt
            }
            if (playerY <= 0f) {
                playerY = 0f
                playerVy = 0f
                if (abs(barrelRollDeg % 360f) < 48f || abs(barrelRollDeg % 360f) > 312f) {
                    nitro = (nitro + 22f).coerceAtMost(100f)
                    pushPopup("هبوط مثالي!", "PERFECT LANDING +NITRO", 0xFF00E676)
                }
                barrelRollDeg = 0f
                barrelRollRate = 0f
                playerPitch = -0.65f
                onImpact?.invoke(false)
            }
        }

        if (flatSpinRate > 0f) {
            flatSpinDeg += flatSpinRate * dt
            flatSpinRate -= 460f * dt
            if (flatSpinDeg >= 360f || flatSpinRate <= 0f) {
                flatSpinDeg = 0f
                flatSpinRate = 0f
            }
        }

        // Gear shifting & RPM telemetry
        val speedKmhNow = (playerSpeedMs * 3.6f).toInt()
        if (speedKmhNow > topSpeedKmh) topSpeedKmh = speedKmhNow
        val maxKmh = (maxBaseSpeedMs * 3.6f * 1.38f).coerceAtLeast(300f)
        val totalRatio = (speedKmhNow / maxKmh).coerceIn(0f, 1.0f)
        val gearFloat = totalRatio * playerSpec.gears
        gear = (gearFloat.toInt() + 1).coerceIn(1, playerSpec.gears)
        rpmRatio = ((gearFloat - (gear - 1)) * 0.72f + 0.28f).coerceIn(0.2f, 1.0f)
        if (gear > lastGear) {
            backfireFlash = 1.0f
            onBackfire?.invoke()
        }
        lastGear = gear

        // Update ghost & rivals
        ghostZ += ghostSpeedMs * dt
        updateRivals(dt)
        checkPropCollisions()
        updateParticles(dt)
        spawnWeatherParticles(dt)

        // Track Event Modes
        if (eventMode == EventMode.INFECTED) {
            infectedTimer -= clampedDt
            if (infectedTimer <= 0f) {
                infectedActive = false
                infectedTimer = 0f
            }
        }
        if (eventMode == EventMode.ELIMINATION) {
            eliminationTimer -= clampedDt
            if (eliminationTimer <= 0f) {
                val posNow = computePosition()
                if (posNow == rivals.size + 1) {
                    eliminated = true
                    phase = RacePhase.FINISHED
                    onCallout?.invoke("تم إقصاؤك!")
                } else {
                    eliminationTimer = 20f
                    pushPopup("إقصاء المتأخر!", "ELIMINATED! +NITRO", 0xFFFF9100)
                    nitro = (nitro + 18f).coerceAtMost(100f)
                }
            }
        }

        // Lead time challenge
        if (computePosition() == 1) {
            leadSec += clampedDt
            challengeTickTimer += clampedDt
            if (challengeTickTimer >= 0.5f) {
                challengeTickTimer = 0f
                updateChallenge("lead", leadSec.toInt())
            }
        }

        // Lap / finish check
        val currentLap = ((playerZ / track.lengthMeters).toInt() + 1).coerceAtMost(track.totalLaps)
        if (currentLap == track.totalLaps && playerZ - track.lengthMeters < playerSpeedMs * dt * 2f && track.totalLaps > 1) {
            pushPopup("اللفة الأخيرة!", "FINAL LAP", 0xFFFFD600)
            onCallout?.invoke("اللفة الأخيرة!")
        }

        if (playerZ >= totalDistance) {
            phase = RacePhase.FINISHED
            val finalPos = computePosition()
            coinsReward += when (finalPos) {
                1 -> 15000L
                2 -> 9500L
                3 -> 6500L
                else -> 3200L
            } + takedowns * 1200L + (totalDriftMeters * 4f).toLong()
            if (finalPos == 1) {
                onCallout?.invoke("المركز الأول! بطل الأسطورة!")
                pushPopup("فوز أسطوري!", "1ST PLACE CHAMPION", 0xFFFFD600)
            } else {
                onCallout?.invoke("انتهى السباق!")
            }
        }
    }

    private fun updateRivals(dt: Float) {
        val seg = segmentAt(playerZ)
        rivals.forEachIndexed { idx, r ->
            if (r.isGhost) {
                r.z = ghostZ
                r.lateralX = sin(elapsedSec * 0.6f) * 0.45f
                return@forEachIndexed
            }
            if (r.wreckedTimer > 0f) {
                r.wreckedTimer -= dt
                r.speedMs *= (1f - dt * 1.4f)
                r.z += r.speedMs * dt
                return@forEachIndexed
            }

            // Rubber-banding keeps races thrilling like Asphalt 8
            val distDiff = r.z - playerZ
            val rubber = when {
                r.isPolice -> if (distDiff > 35f) 0.72f else if (distDiff < -20f) 1.30f else 1.04f
                distDiff > 240f -> 0.80f
                distDiff < -160f -> 1.18f
                else -> 1.0f
            }
            val targetSpd = maxBaseSpeedMs * r.baseSpeedFactor * rubber
            r.speedMs += (targetSpd - r.speedMs) * dt * 1.4f
            r.z += r.speedMs * dt
            r.wheelRot += r.speedMs * dt

            // Subtle AI lane weaving
            if (Random.nextFloat() < 0.008f) {
                r.targetLane = listOf(-0.68f, -0.22f, 0.22f, 0.68f).random()
            }
            if (r.isPolice && abs(r.z - playerZ) < 42f) {
                r.targetLane = playerX
            }
            r.lateralX += (r.targetLane - r.lateralX) * dt * 1.8f
            r.brakeGlow = if (abs(seg.curve) > 0.65f) 0.7f else 0f

            // Collision & Takedown detection
            if (playerY < 1.2f && abs(r.z - playerZ) < 4.5f && abs(r.lateralX - playerX) < 0.30f) {
                val playerAggressive = nitroState != NitroState.NONE || flatSpinRate > 0f || shieldTimer > 0f
                if (playerAggressive && !r.isPolice) {
                    performTakedown(r, if (flatSpinRate > 0f) "360° TAKEDOWN" else "WALL SLAM TAKEDOWN")
                } else if (playerAggressive && r.isPolice) {
                    performTakedown(r, "COP TAKEDOWN!")
                    heatLevel = (heatLevel + 1).coerceAtMost(5)
                } else if (r.isPolice && shieldTimer <= 0f) {
                    playerSpeedMs *= 0.82f
                    screenShake = 0.6f
                    heatLevel = (heatLevel + 1).coerceAtMost(5)
                    pushPopup("احتكاك مع الدورية!", "HEAT LEVEL $heatLevel", 0xFF2979FF)
                    onImpact?.invoke(false)
                    r.lateralX += if (r.lateralX > playerX) 0.35f else -0.35f
                } else {
                    val pushSide = if (r.lateralX > playerX) 0.28f else -0.28f
                    r.lateralX = (r.lateralX + pushSide).coerceIn(-0.95f, 0.95f)
                    if (abs(r.lateralX) > 0.88f) {
                        performTakedown(r, "WALL TAKEDOWN")
                    } else {
                        onImpact?.invoke(false)
                        screenShake = 0.35f
                    }
                }
            }
        }
        // Rank update
        val ordered = (rivals.filter { !it.isPolice && !it.isGhost }.map { it.id to it.z } + listOf(0 to playerZ))
            .sortedByDescending { it.second }
        ordered.forEachIndexed { i, pair ->
            rivals.firstOrNull { it.id == pair.first }?.rank = i + 1
        }
    }

    private fun checkPropCollisions() {
        for (p in props) {
            if (p.smashed) continue
            if (abs(p.z - playerZ) < 5.5f && abs(p.lateralX - playerX) < 0.36f && playerY < 1.5f) {
                p.smashed = true
                when (p.kind) {
                    PropKind.BARREL_RAMP -> {
                        playerVy = 10.5f
                        barrelRollRate = 385f
                        nitro = (nitro + 18f).coerceAtMost(100f)
                        pushPopup("منحدر حلزوني!", "BARREL ROLL", 0xFFFFD600)
                        onBackfire?.invoke()
                    }
                    PropKind.FLAT_SPIN_RAMP -> {
                        playerVy = 9.2f
                        flatSpinRate = 560f
                        nitro = (nitro + 15f).coerceAtMost(100f)
                        pushPopup("قفزة 360°!", "FLAT SPIN JUMP", 0xFF00E5FF)
                        onBackfire?.invoke()
                    }
                    PropKind.DRIFT_GATE -> {
                        val mult = if (drifting) 2 else 1
                        driftPointsTotal += 160 * mult
                        nitro = (nitro + 14f * mult).coerceAtMost(100f)
                        pushPopup(if (drifting) "بوابة دريفت x2!" else "بوابة سرعة", "GATE BONUS", 0xFF00E676)
                    }
                    PropKind.NITRO_BOTTLE -> {
                        nitro = (nitro + 28f).coerceAtMost(100f)
                        shieldCharge = (shieldCharge + 15f).coerceAtMost(100f)
                        pushPopup("أسطوانة نيترو!", "+28% NITRO", 0xFF00E5FF)
                    }
                    PropKind.SMASH_BARRIER, PropKind.SMASH_CONE -> {
                        nitro = (nitro + 9f).coerceAtMost(100f)
                        driftPointsTotal += 90
                        screenShake = 0.28f
                        onImpact?.invoke(false)
                        repeat(14) {
                            spawnParticle(
                                ParticleKind.DEBRIS, p.lateralX, 0.3f, p.z,
                                (Random.nextFloat() - 0.5f) * 3f, 1.5f + Random.nextFloat() * 2.5f, 4f,
                                0.55f, 7f, 0xFFFF9100.toInt()
                            )
                        }
                    }
                    PropKind.SPIKE_STRIP -> {
                        if (shieldTimer <= 0f) {
                            playerSpeedMs *= 0.68f
                            screenShake = 0.8f
                            pushPopup("مسامير شرطة!", "TIRE HIT", 0xFFFF1744)
                            onImpact?.invoke(true)
                        } else {
                            pushPopup("الدرع صد المسامير!", "BLOCKED", 0xFF00E5FF)
                        }
                    }
                    PropKind.SHORTCUT_ARCH -> {
                        nitro = (nitro + 22f).coerceAtMost(100f)
                        driftPointsTotal += 200
                        pushPopup("ممر سري!", "SHORTCUT BONUS", 0xFFE040FB)
                    }
                }
            }
        }
    }

    private fun spawnWeatherParticles(dt: Float) {
        weatherSpawnAcc += dt
        if (weatherSpawnAcc < 0.03f) return
        weatherSpawnAcc = 0f
        when (track.weather) {
            WeatherType.RAIN_NEON -> {
                spawnParticle(
                    ParticleKind.RAIN,
                    (Random.nextFloat() - 0.5f) * 2.4f, 1.4f, playerZ + 30f + Random.nextFloat() * 40f,
                    0f, -3.5f, -15f, 0.45f, 2f, 0x9980D8FF.toInt()
                )
            }
            WeatherType.SNOW_ICE -> {
                spawnParticle(
                    ParticleKind.SNOW,
                    (Random.nextFloat() - 0.5f) * 2.6f, 1.5f, playerZ + 25f + Random.nextFloat() * 45f,
                    (Random.nextFloat() - 0.5f) * 0.4f, -0.7f, -4f, 1.2f, 4.5f, 0xEEFFFFFF.toInt()
                )
            }
            WeatherType.SAND_SUNSET -> {
                spawnParticle(
                    ParticleKind.SMOKE,
                    (Random.nextFloat() - 0.5f) * 2.2f, 0.1f, playerZ + 22f + Random.nextFloat() * 25f,
                    0.8f, 0.2f, -6f, 0.7f, 14f, 0x44FFB74D.toInt()
                )
            }
            WeatherType.NIGHT_CLEAR -> Unit
        }
    }

    fun spawnParticle(
        kind: ParticleKind,
        x: Float, y: Float, z: Float,
        vx: Float, vy: Float, vz: Float,
        life: Float, size: Float, color: Int
    ) {
        val p = particles[nextParticleIdx]
        nextParticleIdx = (nextParticleIdx + 1) % particles.size
        p.active = true
        p.kind = kind
        p.x = x; p.y = y; p.z = z
        p.vx = vx; p.vy = vy; p.vz = vz
        p.life = life; p.maxLife = life
        p.size = size
        p.colorArgb = color
    }

    private fun addSkidMark(z: Float, x: Float) {
        val s = skidMarks[nextSkidIdx]
        nextSkidIdx = (nextSkidIdx + 1) % skidMarks.size
        s.active = true
        s.trackZ = z
        s.lateralX = x
        s.width = 0.08f
        s.alpha = 0.58f
    }

    private fun updateParticles(dt: Float) {
        for (p in particles) {
            if (!p.active) continue
            p.life -= dt
            if (p.life <= 0f) {
                p.active = false
                continue
            }
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.z += p.vz * dt
            if (p.kind == ParticleKind.DEBRIS || p.kind == ParticleKind.SPARK) {
                p.vy -= 7.5f * dt
            }
        }
    }

    fun computePosition(): Int {
        val ahead = rivals.count { !it.isPolice && !it.isGhost && it.z > playerZ }
        return (ahead + 1).coerceIn(1, (rivals.count { !it.isPolice && !it.isGhost } + 1).coerceAtLeast(1))
    }

    fun snapshot(): RaceSnapshot {
        val totalRacers = (rivals.count { !it.isPolice && !it.isGhost } + 1).coerceAtLeast(1)
        val pos = computePosition()
        val progressPct = ((playerZ / totalDistance) * 100f).toInt().coerceIn(0, 100)
        val lap = ((playerZ / track.lengthMeters).toInt() + 1).coerceIn(1, track.totalLaps)
        val speedKmh = (playerSpeedMs * 3.6f).toInt()
        val rpmVal = (rpmRatio * playerSpec.redlineRpm).toInt()
        val dutch = (playerRoll * -5.8f).coerceIn(-7.5f, 7.5f)
        val fov = ((speedKmh / 480f) * 0.25f + if (nitroState == NitroState.SHOCKWAVE) 0.14f else if (nitroState != NitroState.NONE) 0.08f else 0f)
        val rankSuffix = when (pos) { 1 -> "1st"; 2 -> "2nd"; 3 -> "3rd"; else -> "${pos}th" }
        return RaceSnapshot(
            phase = phase,
            countdownSec = countdownSec,
            progressPct = progressPct,
            lap = lap,
            totalLaps = track.totalLaps,
            position = pos,
            totalRacers = totalRacers,
            speedKmh = speedKmh,
            rpmRatio = rpmRatio,
            rpmDisplay = rpmVal,
            gear = gear,
            nitroPct = nitro / 100f,
            nitroState = nitroState,
            shieldPct = shieldCharge / 100f,
            shieldActive = shieldTimer > 0f,
            drifting = drifting,
            currentDriftMeters = currentDriftMeters.toInt(),
            totalDriftMeters = totalDriftMeters.toInt(),
            driftPointsTotal = driftPointsTotal,
            elapsedMs = (elapsedSec * 1000f).toLong(),
            takedowns = takedowns,
            airTimeMs = airTimeMs,
            topSpeedKmh = topSpeedKmh,
            heatLevel = heatLevel,
            slipstreaming = slipstreamFactor > 0.2f,
            tireTempRatio = tireTemp,
            infectedActive = infectedActive,
            infectedTimerSec = infectedTimer,
            eliminationTimerSec = eliminationTimer,
            eliminated = eliminated,
            popups = popups.toList(),
            challenges = challenges.toList(),
            cameraDutchDeg = dutch,
            fovBoost = fov,
            slowMoActive = slowMoTimer > 0f,
            playerRankLabel = rankSuffix,
            backfireFlash = backfireFlash,
            speedLinesAlpha = ((speedKmh - 170f) / 240f).coerceIn(0f, 0.85f) + (if (nitroState != NitroState.NONE) 0.25f else 0f),
            coinsReward = coinsReward,
            isPerfectNitroWindow = perfectWindowTimer > 0f,
            ghostDeltaMeters = (playerZ - ghostZ).toInt(),
            touchDriveLane = touchDriveLane
        )
    }
}
