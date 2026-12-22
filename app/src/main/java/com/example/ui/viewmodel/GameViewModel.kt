package com.example.ui.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.models.AiTuningNote
import com.example.data.models.ControlMode
import com.example.data.models.EventMode
import com.example.data.models.ExhaustTone
import com.example.data.models.FinishType
import com.example.data.models.HypercarCatalog
import com.example.data.models.HypercarSpec
import com.example.data.models.OwnedCar
import com.example.data.models.PlayerProfile
import com.example.data.models.RaceRecord
import com.example.data.models.RimStyle
import com.example.data.models.TrackCatalog
import com.example.data.models.TrackSpec
import com.example.data.repository.AiRaceEngineerRepository
import com.example.data.repository.ConceptResolution
import com.example.data.repository.PlayerRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface AiTextState {
    data object Idle : AiTextState
    data object Loading : AiTextState
    data class Streaming(val text: String) : AiTextState
    data class Success(val text: String) : AiTextState
    data class Error(val message: String) : AiTextState
}

sealed interface AiImageState {
    data object Idle : AiImageState
    data object Loading : AiImageState
    data class Success(val bitmap: Bitmap) : AiImageState
    data class Error(val message: String) : AiImageState
}

data class CrateReward(
    val title: String,
    val rarity: String,
    val rarityColorHex: String,
    val coinsBonus: Long,
    val tokensBonus: Long,
    val unlockedCarName: String? = null
)

class GameViewModel(
    private val playerRepo: PlayerRepository,
    private val aiRepo: AiRaceEngineerRepository
) : ViewModel() {

    val profileState: StateFlow<UiState<PlayerProfile>> = playerRepo.observeProfile()
        .map<PlayerProfile?, UiState<PlayerProfile>> { profile ->
            if (profile != null) UiState.Success(profile) else UiState.Loading
        }
        .catch { err -> emitErrorOrRethrow(err, "فشل تحميل ملف السائق") { emit(it) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val carsState: StateFlow<UiState<List<OwnedCar>>> = playerRepo.observeCars()
        .map<List<OwnedCar>, UiState<List<OwnedCar>>> { UiState.Success(it) }
        .catch { err -> emitErrorOrRethrow(err, "فشل تحميل السيارات") { emit(it) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val recordsState: StateFlow<UiState<List<RaceRecord>>> = playerRepo.observeRaceRecords()
        .map<List<RaceRecord>, UiState<List<RaceRecord>>> { UiState.Success(it) }
        .catch { err -> emitErrorOrRethrow(err, "فشل تحميل السجلات") { emit(it) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val aiNotesState: StateFlow<UiState<List<AiTuningNote>>> = playerRepo.observeAiNotes()
        .map<List<AiTuningNote>, UiState<List<AiTuningNote>>> { UiState.Success(it) }
        .catch { err -> emitErrorOrRethrow(err, "فشل تحميل تقارير الذكاء") { emit(it) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val _selectedTrackId = MutableStateFlow(TrackCatalog.allTracks.first().id)
    val selectedTrackId: StateFlow<String> = _selectedTrackId.asStateFlow()

    private val _selectedEventMode = MutableStateFlow(EventMode.CLASSIC)
    val selectedEventMode: StateFlow<EventMode> = _selectedEventMode.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _aiTextState = MutableStateFlow<AiTextState>(AiTextState.Idle)
    val aiTextState: StateFlow<AiTextState> = _aiTextState.asStateFlow()

    private val _aiImageState = MutableStateFlow<AiImageState>(AiImageState.Idle)
    val aiImageState: StateFlow<AiImageState> = _aiImageState.asStateFlow()

    private val _radioTip = MutableStateFlow<String?>(null)
    val radioTip: StateFlow<String?> = _radioTip.asStateFlow()

    private val _lastCrateReward = MutableStateFlow<CrateReward?>(null)
    val lastCrateReward: StateFlow<CrateReward?> = _lastCrateReward.asStateFlow()

    init {
        viewModelScope.launch {
            playerRepo.ensureStarterData()
        }
    }

    private suspend fun emitErrorOrRethrow(
        error: Throwable,
        fallback: String,
        emitter: suspend (UiState.Error) -> Unit
    ) {
        val firestoreErr = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreErr == null && error is CancellationException) throw error
        emitter(UiState.Error((firestoreErr ?: error).localizedMessage ?: fallback))
    }

    fun clearToast() { _toastMessage.value = null }
    fun clearCrateReward() { _lastCrateReward.value = null }
    fun selectTrack(trackId: String) { _selectedTrackId.value = trackId }
    fun selectEventMode(mode: EventMode) { _selectedEventMode.value = mode }

    fun currentProfile(): PlayerProfile =
        (profileState.value as? UiState.Success)?.data ?: PlayerProfile()

    fun ownedMap(): Map<String, OwnedCar> =
        (carsState.value as? UiState.Success)?.data?.associateBy { it.carId } ?: emptyMap()

    fun currentCarSpec(): HypercarSpec =
        HypercarCatalog.byId(currentProfile().selectedCarId)

    fun currentTrackSpec(): TrackSpec =
        TrackCatalog.byId(_selectedTrackId.value)

    fun bestGhostTimeForTrack(trackId: String): Long? =
        (recordsState.value as? UiState.Success)?.data
            ?.filter { it.trackId == trackId }
            ?.minOfOrNull { it.timeMs }

    fun selectActiveCar(carId: String) {
        viewModelScope.launch {
            val res = playerRepo.updateProfileFields(mapOf("selectedCarId" to carId))
            if (res.isFailure) _toastMessage.value = "تعذّر تغيير السيارة"
        }
    }

    fun purchaseCar(spec: HypercarSpec) {
        val profile = currentProfile()
        if (profile.coins < spec.priceCoins) {
            _toastMessage.value = "عملات غير كافية لفتح ${spec.name}"
            return
        }
        val exists = ownedMap().containsKey(spec.id)
        val newCar = OwnedCar(
            carId = spec.id,
            unlocked = true,
            paintHex = spec.defaultPaintHex,
            caliperHex = spec.defaultCaliperHex,
            gtWingEnabled = spec.defaultGtWing,
            widebodyEnabled = spec.defaultWidebody,
            exhaustTone = spec.defaultExhaust.name
        )
        viewModelScope.launch {
            val r1 = playerRepo.unlockOrUpsertCar(newCar, exists)
            val r2 = playerRepo.updateProfileFields(
                mapOf("coins" to (profile.coins - spec.priceCoins), "selectedCarId" to spec.id)
            )
            _toastMessage.value = if (r1.isSuccess && r2.isSuccess) {
                "مبروك! تم فتح ${spec.name}"
            } else {
                "حدث خطأ أثناء الشراء"
            }
        }
    }

    fun upgradeCarStat(spec: HypercarSpec, stat: String) {
        val profile = currentProfile()
        val owned = ownedMap()[spec.id] ?: return
        val currentLvl = when (stat) {
            "topSpeed" -> owned.topSpeedLvl
            "accel" -> owned.accelLvl
            "handling" -> owned.handlingLvl
            else -> owned.nitroLvl
        }
        if (currentLvl >= 10L) {
            _toastMessage.value = "وصلت هذه القطعة للحد الأقصى!"
            return
        }
        val cost = (currentLvl * 4500L)
        if (profile.coins < cost) {
            _toastMessage.value = "تحتاج إلى $cost عملة للترقية"
            return
        }
        val updated = when (stat) {
            "topSpeed" -> owned.copy(topSpeedLvl = currentLvl + 1L)
            "accel" -> owned.copy(accelLvl = currentLvl + 1L)
            "handling" -> owned.copy(handlingLvl = currentLvl + 1L)
            else -> owned.copy(nitroLvl = currentLvl + 1L)
        }
        viewModelScope.launch {
            playerRepo.unlockOrUpsertCar(updated, existsAlready = true)
            playerRepo.updateProfileFields(mapOf("coins" to (profile.coins - cost)))
            _toastMessage.value = "تمت الترقية إلى المستوى ${currentLvl + 1}!"
        }
    }

    fun customizeCar(
        spec: HypercarSpec,
        paintHex: String? = null,
        finishType: FinishType? = null,
        underglowHex: String? = null,
        underglowEnabled: Boolean? = null,
        rimStyle: RimStyle? = null,
        caliperHex: String? = null,
        gtWingEnabled: Boolean? = null,
        widebodyEnabled: Boolean? = null,
        exhaustTone: ExhaustTone? = null
    ) {
        val owned = ownedMap()[spec.id] ?: return
        val updated = owned.copy(
            paintHex = paintHex ?: owned.paintHex,
            finishType = finishType?.name ?: owned.finishType,
            underglowHex = underglowHex ?: owned.underglowHex,
            underglowEnabled = underglowEnabled ?: owned.underglowEnabled,
            rimStyle = rimStyle?.name ?: owned.rimStyle,
            caliperHex = caliperHex ?: owned.caliperHex,
            gtWingEnabled = gtWingEnabled ?: owned.gtWingEnabled,
            widebodyEnabled = widebodyEnabled ?: owned.widebodyEnabled,
            exhaustTone = exhaustTone?.name ?: owned.exhaustTone
        )
        viewModelScope.launch {
            playerRepo.unlockOrUpsertCar(updated, existsAlready = true)
        }
    }

    fun updateSettings(
        controlMode: ControlMode? = null,
        controlScale: Double? = null,
        controlOpacity: Double? = null,
        soundEnabled: Boolean? = null,
        musicEnabled: Boolean? = null,
        hapticsEnabled: Boolean? = null
    ) {
        val fields = mutableMapOf<String, Any>()
        controlMode?.let { fields["controlMode"] = it.name }
        controlScale?.let { fields["controlScale"] = it.coerceIn(0.6, 1.5) }
        controlOpacity?.let { fields["controlOpacity"] = it.coerceIn(0.3, 1.0) }
        soundEnabled?.let { fields["soundEnabled"] = it }
        musicEnabled?.let { fields["musicEnabled"] = it }
        hapticsEnabled?.let { fields["hapticsEnabled"] = it }
        if (fields.isEmpty()) return
        viewModelScope.launch { playerRepo.updateProfileFields(fields) }
    }

    fun spinDailyWheel() {
        val profile = currentProfile()
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        if (profile.lastWheelSpinDate == today) {
            _toastMessage.value = "لقد استخدمت عجلة الحظ اليوم، عد غداً!"
            return
        }
        val prizes = listOf(12000L to 25L, 25000L to 40L, 18000L to 60L, 40000L to 90L)
        val (coinsGain, tokenGain) = prizes.random()
        viewModelScope.launch {
            playerRepo.updateProfileFields(
                mapOf(
                    "coins" to (profile.coins + coinsGain),
                    "tokens" to (profile.tokens + tokenGain),
                    "lastWheelSpinDate" to today
                )
            )
            _toastMessage.value = "مبروك! ربحت +$coinsGain عملة و +$tokenGain توكن"
        }
    }

    fun openCrate(costTokens: Long, tier: String) {
        val profile = currentProfile()
        if (profile.tokens < costTokens) {
            _toastMessage.value = "توكنز غير كافية لفتح الصندوق"
            return
        }
        val lockedCars = HypercarCatalog.allCars.filter { !ownedMap().containsKey(it.id) }
        val shouldUnlockCar = lockedCars.isNotEmpty() && (tier == "LEGENDARY" || (0..100).random() > 55)
        val pickedCar = if (shouldUnlockCar) lockedCars.random() else null
        val coinsBonus = if (tier == "LEGENDARY") 35000L else 14000L
        val tokenBonus = if (tier == "LEGENDARY") 50L else 15L

        val reward = CrateReward(
            title = if (pickedCar != null) "سيارة خارقة جديدة: ${pickedCar.name}" else "حزمة ترقيات وعملات فاخرة",
            rarity = if (tier == "LEGENDARY") "أسطوري" else "نادر",
            rarityColorHex = if (tier == "LEGENDARY") "#FFD600" else "#00E5FF",
            coinsBonus = coinsBonus,
            tokensBonus = tokenBonus,
            unlockedCarName = pickedCar?.name
        )
        viewModelScope.launch {
            if (pickedCar != null) {
                playerRepo.unlockOrUpsertCar(
                    OwnedCar(
                        carId = pickedCar.id,
                        unlocked = true,
                        paintHex = pickedCar.defaultPaintHex,
                        caliperHex = pickedCar.defaultCaliperHex,
                        gtWingEnabled = pickedCar.defaultGtWing,
                        widebodyEnabled = pickedCar.defaultWidebody,
                        exhaustTone = pickedCar.defaultExhaust.name
                    ),
                    existsAlready = false
                )
            }
            playerRepo.updateProfileFields(
                mapOf(
                    "tokens" to (profile.tokens - costTokens + tokenBonus),
                    "coins" to (profile.coins + coinsBonus)
                )
            )
            _lastCrateReward.value = reward
        }
    }

    fun recordFinishedRace(
        trackId: String,
        eventMode: EventMode,
        carId: String,
        position: Int,
        timeMs: Long,
        topSpeedKmh: Int,
        takedowns: Int,
        driftMeters: Int,
        airTimeMs: Long,
        coinsEarned: Long
    ) {
        val profile = currentProfile()
        val won = position == 1
        val newXp = profile.xp + (if (won) 450L else 220L) + takedowns * 60L
        val newLevel = (1L + newXp / 1000L).coerceAtLeast(profile.level)
        viewModelScope.launch {
            playerRepo.saveRaceRecord(
                RaceRecord(
                    trackId = trackId,
                    eventMode = eventMode.name,
                    carId = carId,
                    position = position.toLong(),
                    timeMs = timeMs.coerceAtLeast(1000L),
                    topSpeedKmh = topSpeedKmh.toLong(),
                    takedowns = takedowns.toLong(),
                    driftMeters = driftMeters.toLong(),
                    airTimeMs = airTimeMs,
                    coinsEarned = coinsEarned
                )
            )
            playerRepo.updateProfileFields(
                mapOf(
                    "coins" to (profile.coins + coinsEarned),
                    "tokens" to (profile.tokens + if (won) 35L else 10L),
                    "xp" to newXp,
                    "level" to newLevel,
                    "totalRaces" to (profile.totalRaces + 1L),
                    "totalWins" to (profile.totalWins + if (won) 1L else 0L),
                    "totalTakedowns" to (profile.totalTakedowns + takedowns),
                    "bestScore" to maxOf(profile.bestScore, (driftMeters * 10L + topSpeedKmh * 5L + takedowns * 500L))
                )
            )
        }
    }

    // --- Real Firebase AI Logic Endpoints ---
    fun askRaceEngineer(prompt: String, deepThinking: Boolean, saveToCloud: Boolean, carId: String?) {
        viewModelScope.launch {
            _aiTextState.value = AiTextState.Loading
            try {
                var finalText = ""
                aiRepo.streamEngineeringAdvice(prompt, deepThinking).collect { partial ->
                    finalText = partial
                    _aiTextState.value = AiTextState.Streaming(partial)
                }
                _aiTextState.value = AiTextState.Success(finalText)
                if (saveToCloud && finalText.isNotBlank()) {
                    playerRepo.saveAiNote(
                        category = if (deepThinking) "TUNING" else "SEARCH",
                        title = prompt.take(80),
                        body = finalText.take(3900),
                        carId = carId
                    )
                }
            } catch (e: TimeoutCancellationException) {
                _aiTextState.value = AiTextState.Error("انتهت مهلة الاتصال بمهندس السباق. حاول مرة أخرى.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("GameViewModel", "AI engineering query failed", e)
                _aiTextState.value = AiTextState.Error(e.localizedMessage ?: "تعذّر الوصول لمهندس السباق الذكي.")
            }
        }
    }

    fun generateConceptCar(prompt: String, resolution: ConceptResolution) {
        viewModelScope.launch {
            _aiImageState.value = AiImageState.Loading
            val res = aiRepo.generateHypercarConcept(prompt, resolution)
            res.fold(
                onSuccess = { bmp -> _aiImageState.value = AiImageState.Success(bmp) },
                onFailure = { e -> _aiImageState.value = AiImageState.Error(e.localizedMessage ?: "تعذّر توليد التصميم.") }
            )
        }
    }

    fun fetchQuickRadioTip() {
        val car = currentCarSpec()
        val track = currentTrackSpec()
        val event = _selectedEventMode.value
        viewModelScope.launch {
            aiRepo.quickRadioTip(car.name, track.arabicName, event.arabicLabel).onSuccess {
                _radioTip.value = it
            }
        }
    }

    fun deleteSavedNote(noteId: String) {
        viewModelScope.launch { playerRepo.deleteAiNote(noteId) }
    }

    companion object {
        fun provideFactory(playerRepo: PlayerRepository, aiRepo: AiRaceEngineerRepository): ViewModelProvider.Factory =
            viewModelFactory {
                initializer { GameViewModel(playerRepo, aiRepo) }
            }
    }
}
