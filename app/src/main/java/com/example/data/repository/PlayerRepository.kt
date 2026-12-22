package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.models.AiTuningNote
import com.example.data.models.ControlMode
import com.example.data.models.HypercarCatalog
import com.example.data.models.OwnedCar
import com.example.data.models.PlayerProfile
import com.example.data.models.RaceRecord
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class PlayerRepository(private val db: FirebaseFirestore) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("يجب تسجيل الدخول بحساب Google أولاً.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun observeProfile(): Flow<PlayerProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            userDoc(uid)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(
                        PlayerProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeCars(): Flow<List<OwnedCar>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/cars"
        emitAll(
            userDoc(uid).collection("cars")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        OwnedCar::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeRaceRecords(): Flow<List<RaceRecord>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/raceRecords"
        emitAll(
            userDoc(uid).collection("raceRecords")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(20)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        RaceRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeAiNotes(): Flow<List<AiTuningNote>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/aiNotes"
        emitAll(
            userDoc(uid).collection("aiNotes")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(25)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        AiTuningNote::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    private fun handleFlowError(error: Throwable, op: OperationType, path: String, uid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val ex = firestoreError ?: (error as? Exception)
        if (ex != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(ex, op, path)
        }
    }

    suspend fun ensureStarterData(): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val profileRef = userDoc(uid)
            path = profileRef.path
            val snap = profileRef.get().await()
            if (!snap.exists()) {
                val displayName = (auth.currentUser?.displayName ?: "سائق الأساطير").take(50).ifBlank { "سائق الأساطير" }
                val profilePayload = mapOf(
                    "userId" to uid,
                    "displayName" to displayName,
                    "coins" to 85000L,
                    "tokens" to 300L,
                    "level" to 1L,
                    "xp" to 0L,
                    "selectedCarId" to "bmw_m3_gtr",
                    "controlMode" to ControlMode.BUTTONS.name,
                    "controlScale" to 1.0,
                    "controlOpacity" to 0.88,
                    "soundEnabled" to true,
                    "musicEnabled" to true,
                    "hapticsEnabled" to true,
                    "bestScore" to 0L,
                    "totalTakedowns" to 0L,
                    "totalRaces" to 0L,
                    "totalWins" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                profileRef.set(profilePayload).await()
            }

            // Ensure starter cars are seeded
            for (spec in HypercarCatalog.allCars.filter { it.starterUnlocked }) {
                val carRef = profileRef.collection("cars").document(spec.id)
                path = carRef.path
                val carSnap = carRef.get().await()
                if (!carSnap.exists()) {
                    carRef.set(
                        mapOf(
                            "userId" to uid,
                            "carId" to spec.id,
                            "unlocked" to true,
                            "topSpeedLvl" to 2L,
                            "accelLvl" to 2L,
                            "handlingLvl" to 2L,
                            "nitroLvl" to 2L,
                            "paintHex" to spec.defaultPaintHex,
                            "finishType" to "CLEARCOAT",
                            "underglowHex" to "#00E5FF",
                            "underglowEnabled" to true,
                            "rimStyle" to "FORGED_SPLIT",
                            "caliperHex" to spec.defaultCaliperHex,
                            "gtWingEnabled" to spec.defaultGtWing,
                            "widebodyEnabled" to spec.defaultWidebody,
                            "exhaustTone" to spec.defaultExhaust.name,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfileFields(fields: Map<String, Any>): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            path = ref.path
            val payload = fields.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun unlockOrUpsertCar(car: OwnedCar, existsAlready: Boolean): Result<Unit> {
        var path = "users/cars"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("cars").document(car.carId)
            path = ref.path
            if (existsAlready) {
                ref.update(
                    mapOf(
                        "unlocked" to car.unlocked,
                        "topSpeedLvl" to car.topSpeedLvl.coerceIn(1L, 10L),
                        "accelLvl" to car.accelLvl.coerceIn(1L, 10L),
                        "handlingLvl" to car.handlingLvl.coerceIn(1L, 10L),
                        "nitroLvl" to car.nitroLvl.coerceIn(1L, 10L),
                        "paintHex" to car.paintHex,
                        "finishType" to car.finishType,
                        "underglowHex" to car.underglowHex,
                        "underglowEnabled" to car.underglowEnabled,
                        "rimStyle" to car.rimStyle,
                        "caliperHex" to car.caliperHex,
                        "gtWingEnabled" to car.gtWingEnabled,
                        "widebodyEnabled" to car.widebodyEnabled,
                        "exhaustTone" to car.exhaustTone,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "carId" to car.carId,
                        "unlocked" to car.unlocked,
                        "topSpeedLvl" to car.topSpeedLvl.coerceIn(1L, 10L),
                        "accelLvl" to car.accelLvl.coerceIn(1L, 10L),
                        "handlingLvl" to car.handlingLvl.coerceIn(1L, 10L),
                        "nitroLvl" to car.nitroLvl.coerceIn(1L, 10L),
                        "paintHex" to car.paintHex,
                        "finishType" to car.finishType,
                        "underglowHex" to car.underglowHex,
                        "underglowEnabled" to car.underglowEnabled,
                        "rimStyle" to car.rimStyle,
                        "caliperHex" to car.caliperHex,
                        "gtWingEnabled" to car.gtWingEnabled,
                        "widebodyEnabled" to car.widebodyEnabled,
                        "exhaustTone" to car.exhaustTone,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveRaceRecord(record: RaceRecord): Result<Unit> {
        var path = "users/raceRecords"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("raceRecords").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "trackId" to record.trackId,
                    "eventMode" to record.eventMode,
                    "carId" to record.carId,
                    "position" to record.position.coerceIn(1L, 8L),
                    "timeMs" to record.timeMs.coerceIn(1000L, 3600000L),
                    "topSpeedKmh" to record.topSpeedKmh.coerceIn(0L, 650L),
                    "takedowns" to record.takedowns.coerceIn(0L, 100L),
                    "driftMeters" to record.driftMeters.coerceIn(0L, 50000L),
                    "airTimeMs" to record.airTimeMs.coerceIn(0L, 600000L),
                    "coinsEarned" to record.coinsEarned.coerceIn(0L, 100000L),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAiNote(category: String, title: String, body: String, carId: String?): Result<Unit> {
        var path = "users/aiNotes"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("aiNotes").document()
            path = ref.path
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "category" to category.take(20),
                "title" to title.trim().take(120).ifBlank { "تقرير هندسي" },
                "body" to body.trim().take(4000).ifBlank { "لا يوجد محتوى" },
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (!carId.isNullOrBlank()) {
                payload["carId"] = carId.take(50)
            }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAiNote(noteId: String): Result<Unit> {
        var path = "users/aiNotes/$noteId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("aiNotes").document(noteId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
