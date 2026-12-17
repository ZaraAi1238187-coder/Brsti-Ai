package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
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
import java.security.SecureRandom

class ZaraFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val secureRandom = SecureRandom()

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Firestore एक्सेस करने से पहले Google से साइन इन करना आवश्यक है।")
    }

    suspend fun checkIsAdmin(user: FirebaseUser): Boolean {
        val emailMatches = user.email?.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) == true &&
            user.isEmailVerified
        if (emailMatches) return true

        val path = "admins/${user.uid}"
        return try {
            val snap = db.collection("admins").document(user.uid).get().await()
            snap.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            false
        }
    }

    suspend fun ensureUserProfile(
        user: FirebaseUser,
        deviceModel: String,
        locationText: String
    ): Result<Unit> {
        val uid = user.uid
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            val safeName = (user.displayName?.takeIf { it.isNotBlank() } ?: "Brsti User").take(80)
            val safeEmail = (user.email ?: "").take(120)
            val safeDevice = deviceModel.take(120)
            val safeLocation = locationText.take(200)

            if (!snap.exists()) {
                val createPayload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "deviceModel" to safeDevice,
                    "locationText" to safeLocation,
                    "selectedVoice" to "Nanachan - Alluring",
                    "premiumActive" to false,
                    "premiumExpiresAtMillis" to 0L,
                    "banned" to false,
                    "trialSecondsUsed" to 0L,
                    "dailyUsageDate" to "",
                    "activatedCode" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "lastActiveAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createPayload).await()
            } else {
                val isBanned = snap.getBoolean("banned") == true
                if (!isBanned) {
                    val existingLoc = snap.getString("locationText").orEmpty()
                    val resolvedLocation = if (
                        safeLocation.isNotBlank() &&
                        !safeLocation.startsWith("लोकेशन अनुमति")
                    ) {
                        safeLocation
                    } else if (existingLoc.isNotBlank()) {
                        existingLoc
                    } else {
                        safeLocation
                    }
                    docRef.update(
                        mapOf(
                            "displayName" to safeName,
                            "deviceModel" to safeDevice,
                            "locationText" to resolvedLocation,
                            "updatedAt" to FieldValue.serverTimestamp(),
                            "lastActiveAt" to FieldValue.serverTimestamp()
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

    fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        require(uid.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    /**
     * Public non-secret config stream readable on ALL phones (even without login):
     * Server Shutdown status, Buy Website URL, Daily Free Minutes, Owner Name/Telegram/WhatsApp,
     * About/Privacy copy, Announcements, and Custom Games list!
     */
    fun observePublicAppConfig(): Flow<AppConfig> = flow {
        emitAll(
            db.collection("publicConfig").document("main")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            AppConfig::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: AppConfig()
                    } else {
                        AppConfig()
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(AppConfig())
                }
        )
    }

    /**
     * Full authenticated app config stream (includes Admin-managed ElevenLabs / Firebase Web keys).
     */
    fun observeAppConfig(): Flow<AppConfig> = flow {
        val uid = requireUserId()
        val path = "appConfig/main"
        emitAll(
            db.collection("appConfig").document("main")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            AppConfig::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: AppConfig()
                    } else {
                        AppConfig()
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeMessages(uid: String): Flow<List<ChatMessage>> = flow {
        require(uid.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$uid/messages"
        emitAll(
            db.collection("users").document(uid).collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun updateUserTelemetry(
        uid: String,
        deviceModel: String? = null,
        locationText: String? = null,
        selectedVoice: String? = null,
        trialSecondsUsed: Long? = null,
        dailyUsageDate: String? = null
    ): Result<Unit> {
        val path = "users/$uid"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid) { "Cross-user telemetry update rejected." }
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp(),
                "lastActiveAt" to FieldValue.serverTimestamp()
            )
            if (deviceModel != null) updates["deviceModel"] = deviceModel.take(120)
            if (locationText != null) updates["locationText"] = locationText.take(200)
            if (selectedVoice != null) updates["selectedVoice"] = selectedVoice.take(60)
            if (trialSecondsUsed != null) {
                updates["trialSecondsUsed"] = trialSecondsUsed.coerceIn(0L, 86400L)
            }
            if (dailyUsageDate != null) updates["dailyUsageDate"] = dailyUsageDate.take(20)
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveChatMessage(uid: String, sender: String, content: String): Result<Unit> {
        val path = "users/$uid/messages"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid) { "Cross-user message write rejected." }
            val trimmed = content.trim().take(4000)
            if (trimmed.isEmpty()) return Result.success(Unit)
            val safeSender = if (sender == "zara") "zara" else "user"
            val docRef = db.collection("users").document(uid).collection("messages").document()
            docRef.set(
                mapOf(
                    "sender" to safeSender,
                    "content" to trimmed,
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

    suspend fun clearChatHistory(uid: String): Result<Unit> {
        val path = "users/$uid/messages"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid) { "Cross-user delete rejected." }
            val snap = db.collection("users").document(uid).collection("messages").get().await()
            if (snap.isEmpty) return Result.success(Unit)
            snap.documents.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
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

    suspend fun redeemPromoCode(
        uid: String,
        email: String,
        rawCode: String
    ): Result<String> {
        val code = rawCode.trim()
        if (!code.matches(Regex("^[0-9]{6}$"))) {
            return Result.failure(IllegalArgumentException("कृपया सही 6 अंकों का कोड दर्ज करें।"))
        }
        val codePath = "promoCodes/$code"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid) { "Cross-user redemption rejected." }

            val codeRef = db.collection("promoCodes").document(code)
            val codeSnap = codeRef.get().await()
            if (!codeSnap.exists()) {
                return Result.failure(IllegalStateException("यह 6 अंकों का कोड मान्य नहीं है।"))
            }
            val alreadyUsed = codeSnap.getBoolean("used") == true
            if (alreadyUsed) {
                return Result.failure(IllegalStateException("यह कोड पहले ही उपयोग किया जा चुका है।"))
            }

            val userRef = db.collection("users").document(uid)
            val batch = db.batch()
            batch.update(
                codeRef,
                mapOf(
                    "used" to true,
                    "usedByUid" to uid,
                    "usedByEmail" to email.take(120),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                userRef,
                mapOf(
                    "premiumActive" to true,
                    "premiumExpiresAtMillis" to 0L,
                    "activatedCode" to code,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, codePath)
            Result.failure(e)
        }
    }

    // --- Admin-only Queries & Operations ---

    fun observeAllUsers(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        val path = "users"
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.lastActiveAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllPromoCodes(): Flow<List<PromoCode>> = flow {
        val uid = requireUserId()
        val path = "promoCodes"
        emitAll(
            db.collection("promoCodes")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        PromoCode::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun upsertDeviceSession(
        deviceId: String,
        installSessionId: String,
        displayName: String,
        phoneModel: String,
        locationText: String,
        selectedVoice: String = "Nanachan - Alluring",
        hasGeminiKey: Boolean = true
    ): Result<Unit> {
        val cleanId = deviceId.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(64)
        if (cleanId.length < 4) return Result.failure(IllegalArgumentException("Invalid device ID"))
        val path = "deviceSessions/$cleanId"
        return try {
            val docRef = db.collection("deviceSessions").document(cleanId)
            val snap = docRef.get().await()
            val safeName = displayName.trim().ifBlank { phoneModel.ifBlank { "Brsti User" } }.take(80)
            val safePhone = phoneModel.trim().ifBlank { "Android Phone" }.take(120)
            val safeLoc = locationText.trim().take(200)
            val safeVoice = selectedVoice.trim().ifBlank { "Nanachan - Alluring" }.take(60)
            val safeSession = installSessionId.trim().ifBlank { "SES-LIVE" }.take(64)

            if (!snap.exists()) {
                val payload = mapOf(
                    "deviceId" to cleanId,
                    "installSessionId" to safeSession,
                    "displayName" to safeName,
                    "phoneModel" to safePhone,
                    "locationText" to safeLoc,
                    "selectedVoice" to safeVoice,
                    "hasGeminiKey" to hasGeminiKey,
                    "banned" to false,
                    "premiumActive" to false,
                    "premiumExpiresAtMillis" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "lastActiveAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val isBanned = snap.getBoolean("banned") == true
                if (!isBanned) {
                    val existingLoc = snap.getString("locationText").orEmpty()
                    val resolvedLoc = if (
                        safeLoc.isNotBlank() &&
                        !safeLoc.startsWith("लोकेशन अनुमति") &&
                        !safeLoc.startsWith("Location permission")
                    ) {
                        safeLoc
                    } else if (existingLoc.isNotBlank()) {
                        existingLoc
                    } else {
                        safeLoc
                    }
                    docRef.update(
                        mapOf(
                            "installSessionId" to safeSession,
                            "displayName" to safeName,
                            "phoneModel" to safePhone,
                            "locationText" to resolvedLoc,
                            "selectedVoice" to safeVoice,
                            "hasGeminiKey" to hasGeminiKey,
                            "updatedAt" to FieldValue.serverTimestamp(),
                            "lastActiveAt" to FieldValue.serverTimestamp()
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

    fun observeDeviceSession(deviceId: String): Flow<DeviceSession?> = flow {
        val cleanId = deviceId.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(64)
        if (cleanId.length < 4) {
            emit(null)
            return@flow
        }
        emitAll(
            db.collection("deviceSessions").document(cleanId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            DeviceSession::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(null)
                }
        )
    }

    fun observeAllDeviceSessions(): Flow<List<DeviceSession>> = flow {
        requireUserId()
        emitAll(
            db.collection("deviceSessions")
                .orderBy("lastActiveAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        DeviceSession::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(emptyList())
                }
        )
    }

    suspend fun adminGiftUserPremium(
        targetUid: String,
        active: Boolean,
        durationDays: Int = 0 // 0 = Lifetime
    ): Result<Unit> {
        val isDevice = targetUid.startsWith("dev_")
        val col = if (isDevice) "deviceSessions" else "users"
        val docId = if (isDevice) targetUid.removePrefix("dev_") else targetUid
        val path = "$col/$docId"
        return try {
            requireUserId()
            require(docId.isNotBlank())
            val expiresAt = if (!active || durationDays <= 0) {
                0L
            } else {
                System.currentTimeMillis() + (durationDays.toLong() * 86_400_000L)
            }
            db.collection(col).document(docId).update(
                mapOf(
                    "premiumActive" to active,
                    "premiumExpiresAtMillis" to expiresAt,
                    "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun adminSetUserBanned(targetUid: String, banned: Boolean): Result<Unit> {
        val isDevice = targetUid.startsWith("dev_")
        val col = if (isDevice) "deviceSessions" else "users"
        val docId = if (isDevice) targetUid.removePrefix("dev_") else targetUid
        val path = "$col/$docId"
        return try {
            requireUserId()
            require(docId.isNotBlank())
            db.collection(col).document(docId).update(
                mapOf(
                    "banned" to banned,
                    "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun adminDeleteUserOrDevice(targetUid: String): Result<Unit> {
        val isDevice = targetUid.startsWith("dev_")
        val col = if (isDevice) "deviceSessions" else "users"
        val docId = if (isDevice) targetUid.removePrefix("dev_") else targetUid
        val path = "$col/$docId"
        return try {
            requireUserId()
            require(docId.isNotBlank())
            db.collection(col).document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun adminPruneInactiveDevices(staleThresholdMs: Long = 30L * 60_000L): Result<Int> {
        return try {
            requireUserId()
            val now = System.currentTimeMillis()
            val snap = db.collection("deviceSessions").get().await()
            var removed = 0
            snap.documents.forEach { doc ->
                val banned = doc.getBoolean("banned") == true
                val hasKey = doc.getBoolean("hasGeminiKey") != false
                val lastMs = doc.getTimestamp("lastActiveAt")?.toDate()?.time ?: 0L
                val isStale = lastMs > 0L && (now - lastMs) > staleThresholdMs
                if (!banned && (!hasKey || isStale)) {
                    doc.reference.delete().await()
                    removed++
                }
            }
            Result.success(removed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun adminResetUserTrial(targetUid: String): Result<Unit> {
        if (targetUid.startsWith("dev_")) return Result.success(Unit)
        val path = "users/$targetUid"
        return try {
            requireUserId()
            require(targetUid.isNotBlank())
            db.collection("users").document(targetUid).update(
                mapOf(
                    "trialSecondsUsed" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun adminGeneratePromoCode(note: String): Result<String> {
        val adminUid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val cleanNote = note.trim().take(100)
        repeat(8) {
            val code = (100000 + secureRandom.nextInt(900000)).toString()
            val path = "promoCodes/$code"
            try {
                val docRef = db.collection("promoCodes").document(code)
                val existing = docRef.get().await()
                if (!existing.exists()) {
                    docRef.set(
                        mapOf(
                            "code" to code,
                            "used" to false,
                            "createdByUid" to adminUid,
                            "usedByUid" to "",
                            "usedByEmail" to "",
                            "note" to cleanNote,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    syncActiveCodeHashesToPublicConfig(adminUid)
                    return Result.success(code)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.CREATE, path)
                return Result.failure(e)
            }
        }
        return Result.failure(IllegalStateException("नया 6 अंकों का कोड बनाने में त्रुटि हुई। पुनः प्रयास करें।"))
    }

    suspend fun adminDeletePromoCode(code: String): Result<Unit> {
        val path = "promoCodes/$code"
        return try {
            val adminUid = requireUserId()
            db.collection("promoCodes").document(code).delete().await()
            syncActiveCodeHashesToPublicConfig(adminUid)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private suspend fun syncActiveCodeHashesToPublicConfig(adminUid: String) {
        try {
            val snap = db.collection("promoCodes").get().await()
            val hashes = snap.documents.mapNotNull { doc ->
                val used = doc.getBoolean("used") == true
                val code = doc.getString("code").orEmpty()
                if (!used && code.length == 6) hashSixDigitPromoCode(code) else null
            }
            val hashesJson = serializeHashSet(hashes)
            val pubRef = db.collection("publicConfig").document("main")
            val pubSnap = pubRef.get().await()
            if (pubSnap.exists()) {
                pubRef.update(
                    mapOf(
                        "activeCodeHashesJson" to hashesJson,
                        "updatedByUid" to adminUid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val base = AppConfig(activeCodeHashesJson = hashesJson)
                adminSaveFullConfig(base)
            }
        } catch (_: Exception) {
            // Non-fatal sync helper
        }
    }

    suspend fun adminSaveFullConfig(config: AppConfig): Result<Unit> {
        val path = "appConfig/main"
        return try {
            val adminUid = requireUserId()
            fun validateUrl(raw: String, label: String): String {
                val c = raw.trim().take(320)
                if (c.isNotEmpty() && !c.startsWith("https://") && !c.startsWith("http://")) {
                    throw IllegalArgumentException("$label https:// या http:// से शुरू होना चाहिए।")
                }
                return c
            }

            val cleanWebsite = validateUrl(config.premiumWebsiteUrl, "वेबसाइट लिंक")
            val cleanTelegram = validateUrl(config.telegramUrl, "Telegram लिंक")
            val cleanWhatsapp = validateUrl(config.whatsappUrl, "WhatsApp लिंक")

            // Preserve existing activeCodeHashesJson so saving settings never wipes active codes
            val existingHashes = try {
                db.collection("publicConfig").document("main").get().await()
                    .getString("activeCodeHashesJson")
                    .orEmpty()
                    .ifBlank { config.activeCodeHashesJson }
            } catch (_: Exception) {
                config.activeCodeHashesJson
            }

            val publicFields = mutableMapOf<String, Any>(
                "premiumWebsiteUrl" to cleanWebsite,
                "websiteConnected" to config.websiteConnected,
                "freeTrialMinutes" to config.freeTrialMinutes.coerceIn(1L, 120L),
                "announcementHindi" to config.announcementHindi.trim().take(300),
                "serverShutdown" to config.serverShutdown,
                "serverShutdownMessage" to config.serverShutdownMessage.trim().take(300),
                "limitPopupTitle" to config.limitPopupTitle.trim().take(120).ifBlank { "Today's free minutes are used up" },
                "limitPopupMessage" to config.limitPopupMessage.trim().take(350),
                "licensePriceText" to config.licensePriceText.trim().take(40).ifBlank { "₹999" },
                "plan7DaysPriceText" to config.plan7DaysPriceText.trim().take(40).ifBlank { "₹199" },
                "plan30DaysPriceText" to config.plan30DaysPriceText.trim().take(40).ifBlank { "₹499" },
                "licenseDiscountText" to config.licenseDiscountText.trim().take(80),
                "licenseSubtitle" to config.licenseSubtitle.trim().take(120),
                "licensePerksText" to config.licensePerksText.trim().take(400),
                "ownerName" to config.ownerName.trim().take(80).ifBlank { "Brsti Ai Official" },
                "aboutTagline" to config.aboutTagline.trim().take(120),
                "aboutDescription" to config.aboutDescription.trim().take(400),
                "telegramUrl" to cleanTelegram,
                "whatsappUrl" to cleanWhatsapp,
                "privacyContactText" to config.privacyContactText.trim().take(180),
                "customGamesJson" to config.customGamesJson.take(8000),
                "activeCodeHashesJson" to existingHashes.take(12000),
                "premiumButtonsJson" to config.premiumButtonsJson.take(4000),
                "updatedByUid" to adminUid,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            // 1. Write public non-secret config to publicConfig/main so ALL phones receive live updates
            val pubRef = db.collection("publicConfig").document("main")
            val pubSnap = pubRef.get().await()
            if (pubSnap.exists()) {
                pubRef.update(publicFields).await()
            } else {
                pubRef.set(publicFields + ("createdAt" to FieldValue.serverTimestamp())).await()
            }

            // 2. Write full config (including Admin-managed cloud keys) to authenticated appConfig/main
            val fullFields = publicFields + mapOf(
                "cloudElevenLabsApiKey" to config.cloudElevenLabsApiKey.trim().take(160),
                "cloudElevenLabsVoiceId" to config.cloudElevenLabsVoiceId.trim().take(80),
                "cloudFirebaseWebApiKey" to config.cloudFirebaseWebApiKey.trim().take(160)
            )
            val appRef = db.collection("appConfig").document("main")
            val appSnap = appRef.get().await()
            if (appSnap.exists()) {
                appRef.update(fullFields).await()
            } else {
                appRef.set(fullFields + ("createdAt" to FieldValue.serverTimestamp())).await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
