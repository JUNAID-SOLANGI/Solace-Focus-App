package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class SolaceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUid: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        check(uid == expectedUid) { "Signed-in user changed; refusing cross-user operation." }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun sessionsCol(uid: String) = userDoc(uid).collection("sessions")

    fun observeProfile(userId: String): Flow<UserProfile> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid"
        emitAll(
            userDoc(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: UserProfile(userId = uid)
                    } else {
                        UserProfile(userId = uid)
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeSessions(userId: String): Flow<List<FocusSession>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/sessions"
        emitAll(
            sessionsCol(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FocusSession::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.endTimeMs }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val ref = userDoc(uid)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "minutes" to 25L,
                    "goalMinutes" to 60L,
                    "companion" to "bunny",
                    "ownedItems" to emptyList<String>(),
                    "extraCoins" to 0L,
                    "claimedQuests" to emptyList<String>(),
                    "soundMode" to "off",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addSession(
        userId: String,
        startTimeMs: Long,
        endTimeMs: Long,
        seconds: Long,
        intent: String,
        note: String,
        mood: Int,
        harvested: Boolean = false,
        customId: String? = null,
    ): Result<String> {
        val sanitizedId = (customId?.takeIf { it.matches(Regex("^[a-zA-Z0-9_\\-]+$")) && it.length <= 128 })
            ?: ("sess_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}")
        val path = "users/$userId/sessions/$sanitizedId"
        return try {
            val uid = requireUserId(userId)
            val safeSeconds = seconds.coerceIn(1L, 86400L)
            val safeIntent = intent.trim().take(100)
            val safeNote = note.trim().take(1000)
            val safeMood = mood.coerceIn(0, 3).toLong()
            val payload = mapOf(
                "userId" to uid,
                "startTimeMs" to startTimeMs.coerceAtLeast(1L),
                "endTimeMs" to endTimeMs.coerceAtLeast(1L),
                "seconds" to safeSeconds,
                "intent" to safeIntent,
                "note" to safeNote,
                "mood" to safeMood,
                "harvested" to harvested,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            sessionsCol(uid).document(sanitizedId).set(payload).await()
            Result.success(sanitizedId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSessionReflection(
        userId: String,
        sessionId: String,
        note: String,
        mood: Int,
    ): Result<Unit> {
        val path = "users/$userId/sessions/$sessionId"
        return try {
            val uid = requireUserId(userId)
            require(sessionId.isNotBlank()) { "Session ID must not be blank" }
            val safeNote = note.trim().take(1000)
            val safeMood = mood.coerceIn(0, 3).toLong()
            sessionsCol(uid).document(sessionId).update(
                mapOf(
                    "note" to safeNote,
                    "mood" to safeMood,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSession(userId: String, sessionId: String): Result<Unit> {
        val path = "users/$userId/sessions/$sessionId"
        return try {
            val uid = requireUserId(userId)
            require(sessionId.isNotBlank()) { "Session ID must not be blank" }
            sessionsCol(uid).document(sessionId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun harvestSession(userId: String, sessionId: String): Result<Unit> {
        val path = "users/$userId/sessions/$sessionId"
        return try {
            val uid = requireUserId(userId)
            require(sessionId.isNotBlank()) { "Session ID must not be blank" }
            ensureUserProfile(uid)
            val batch = db.batch()
            batch.update(
                sessionsCol(uid).document(sessionId),
                mapOf(
                    "harvested" to true,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                userDoc(uid),
                mapOf(
                    "extraCoins" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun harvestAllRipe(userId: String, ripeSessionIds: List<String>): Result<Unit> {
        if (ripeSessionIds.isEmpty()) return Result.success(Unit)
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            ensureUserProfile(uid)
            val chunks = ripeSessionIds.chunked(400)
            for ((index, chunk) in chunks.withIndex()) {
                val batch = db.batch()
                for (sessionId in chunk) {
                    batch.update(
                        sessionsCol(uid).document(sessionId),
                        mapOf(
                            "harvested" to true,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
                if (index == chunks.lastIndex) {
                    batch.update(
                        userDoc(uid),
                        mapOf(
                            "extraCoins" to FieldValue.increment(ripeSessionIds.size.toLong()),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMinutes(userId: String, minutes: Int): Result<Unit> =
        updateProfileFields(userId, mapOf("minutes" to minutes.coerceIn(1, 180).toLong()))

    suspend fun updateGoalMinutes(userId: String, goalMinutes: Int): Result<Unit> =
        updateProfileFields(userId, mapOf("goalMinutes" to goalMinutes.coerceIn(10, 600).toLong()))

    suspend fun updateSoundMode(userId: String, soundMode: SoundMode): Result<Unit> =
        updateProfileFields(userId, mapOf("soundMode" to soundMode.id))

    suspend fun equipOrBuyCompanion(
        userId: String,
        companion: CompanionType,
        newOwnedItems: List<String>,
        purchased: Boolean,
    ): Result<Unit> {
        val fields = if (purchased) {
            mapOf(
                "ownedItems" to newOwnedItems.distinct().take(20),
                "companion" to companion.id,
            )
        } else {
            mapOf("companion" to companion.id)
        }
        return updateProfileFields(userId, fields)
    }

    suspend fun buyDecor(userId: String, newOwnedItems: List<String>): Result<Unit> =
        updateProfileFields(userId, mapOf("ownedItems" to newOwnedItems.distinct().take(20)))

    suspend fun claimQuest(
        userId: String,
        newClaimedQuests: List<String>,
        reward: Int,
    ): Result<Unit> = updateProfileFields(
        userId,
        mapOf(
            "claimedQuests" to newClaimedQuests.distinct().take(300),
            "extraCoins" to FieldValue.increment(reward.coerceAtLeast(0).toLong()),
        )
    )

    suspend fun deleteAllSessions(userId: String, sessionIds: List<String>): Result<Unit> {
        if (sessionIds.isEmpty()) return Result.success(Unit)
        val path = "users/$userId/sessions"
        return try {
            val uid = requireUserId(userId)
            for (chunk in sessionIds.chunked(400)) {
                val batch = db.batch()
                for (id in chunk) {
                    batch.delete(sessionsCol(uid).document(id))
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun importBackup(
        userId: String,
        sessionsToAdd: List<FocusSession>,
        mergedOwned: List<String>,
        companion: String,
        extraCoins: Long,
        mergedClaimed: List<String>,
        goalMinutes: Long,
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            ensureUserProfile(uid)
            userDoc(uid).update(
                mapOf(
                    "ownedItems" to mergedOwned.distinct().take(20),
                    "companion" to companion,
                    "extraCoins" to extraCoins.coerceIn(0L, 1_000_000L),
                    "claimedQuests" to mergedClaimed.distinct().take(300),
                    "goalMinutes" to goalMinutes.coerceIn(10L, 600L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            for (chunk in sessionsToAdd.chunked(400)) {
                val batch = db.batch()
                for (s in chunk) {
                    val docId = s.id.takeIf { it.matches(Regex("^[a-zA-Z0-9_\\-]+$")) && it.length <= 128 }
                        ?: ("imp_${UUID.randomUUID().toString().take(10)}")
                    val payload = mapOf(
                        "userId" to uid,
                        "startTimeMs" to s.startTimeMs.coerceAtLeast(1L),
                        "endTimeMs" to s.endTimeMs.coerceAtLeast(1L),
                        "seconds" to s.seconds.coerceIn(1L, 86400L),
                        "intent" to s.intent.take(100),
                        "note" to s.note.take(1000),
                        "mood" to s.mood.coerceIn(0L, 3L),
                        "harvested" to s.harvested,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                    batch.set(sessionsCol(uid).document(docId), payload)
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun updateProfileFields(
        userId: String,
        fields: Map<String, Any>,
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            ensureUserProfile(uid)
            val payload = fields.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            userDoc(uid).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
