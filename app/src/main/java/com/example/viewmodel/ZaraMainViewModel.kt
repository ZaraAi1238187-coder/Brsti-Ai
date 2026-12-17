package com.example.viewmodel

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppConfig
import com.example.data.ChatMessage
import com.example.data.DeviceSession
import com.example.data.DeviceTelemetryHelper
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.ZaraAiEngine
import com.example.data.ZaraFirestoreRepository
import com.example.data.ZaraPreferences
import com.example.data.hashSixDigitPromoCode
import com.example.data.parseHashSet
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "ZaraMainVM"

data class AccessStatus(
    val isAdmin: Boolean = false,
    val isPremium: Boolean = false,
    val isBanned: Boolean = false,
    val isServerShutdown: Boolean = false,
    val serverShutdownMessage: String = "",
    val trialTotalSeconds: Long = 600L,
    val trialSecondsUsed: Long = 0L,
    val remainingSeconds: Long = 600L,
    val isTrialExpired: Boolean = false
)

class ZaraMainViewModel(
    private val appContext: Context,
    private val repository: ZaraFirestoreRepository,
    private val aiEngine: ZaraAiEngine,
    private val preferences: ZaraPreferences,
    private val currentUserId: String?,
    private val currentUserEmail: String
) : ViewModel() {

    private val isAuthenticated: Boolean = !currentUserId.isNullOrBlank()
    private val todayKey: String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    private val stableDeviceId: String = DeviceTelemetryHelper.getStableDeviceId(appContext)

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    val deviceSessionState: StateFlow<DeviceSession?> = repository.observeDeviceSession(stableDeviceId)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = null
        )

    private val _localTrialSeconds = MutableStateFlow(0L)
    private var lastSyncedSeconds = -1L

    private val _streamingReply = MutableStateFlow<String?>(null)
    val streamingReply: StateFlow<String?> = _streamingReply.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _aiError = MutableStateFlow<String?>(null)
    val aiError: StateFlow<String?> = _aiError.asStateFlow()

    private val _codeStatusMessage = MutableStateFlow<String?>(null)
    val codeStatusMessage: StateFlow<String?> = _codeStatusMessage.asStateFlow()

    private val _codeRedeeming = MutableStateFlow(false)
    val codeRedeeming: StateFlow<Boolean> = _codeRedeeming.asStateFlow()

    val autoSpeakHindi: StateFlow<Boolean> = preferences.autoSpeakHindiFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = true
    )

    val userGeminiApiKey: StateFlow<String> = preferences.userGeminiApiKeyFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = ""
    )

    val memories: StateFlow<List<String>> = preferences.localMemoriesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = emptyList()
    )

    val autoRemember: StateFlow<Boolean> = preferences.autoRememberFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = true
    )

    // STRICT ADMIN-ONLY ROMANTIC MODE: Only verified Admin gets romantic "বেবি/সোনা/বাবু/জান" mode!
    // Regular users NEVER receive girlfriend/romantic nicknames!
    val girlfriendMode: StateFlow<Boolean> = combine(
        isAdmin,
        preferences.girlfriendModeFlow
    ) { admin, prefEnabled ->
        admin && (prefEnabled || true)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = false
    )

    val appLanguage: StateFlow<String> = preferences.appLanguageFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = "bn"
    )

    val userDisplayName: StateFlow<String> = preferences.userDisplayNameFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = ""
    )

    val voiceGuardianEnabled: StateFlow<Boolean> = preferences.voiceGuardianEnabledFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = false
    )

    val voiceGuardianProfile: StateFlow<String> = preferences.voiceGuardianProfileFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = ""
    )

    val voiceGuardianSensitivity: StateFlow<String> = preferences.voiceGuardianSensitivityFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = "balanced"
    )

    val floatingOverlayEnabled: StateFlow<Boolean> = preferences.floatingOverlayEnabledFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = false
    )

    val autonomousCharacter: StateFlow<Boolean> = preferences.autonomousCharacterFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = true
    )

    val voiceFeatureActive: StateFlow<Boolean> = preferences.voiceFeatureActiveFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = true
    )

    val alwaysActive24x7: StateFlow<Boolean> = preferences.alwaysActive24x7Flow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = true
    )

    // STRICT SUPER-ADMIN-ONLY FEATURE: Only Admin hears incoming message/notification alerts aloud!
    val notificationReaderEnabled: StateFlow<Boolean> = combine(
        isAdmin,
        preferences.notificationReaderEnabledFlow
    ) { admin, prefEnabled ->
        admin && prefEnabled
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = false
    )

    val callScreeningEnabled: StateFlow<Boolean> = preferences.callScreeningEnabledFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = true
    )

    val callScreeningBlockUnknown: StateFlow<Boolean> = preferences.callScreeningBlockUnknownFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = false
    )

    val callScreeningVipNumbers: StateFlow<String> = preferences.callScreeningVipNumbersFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = ""
    )

    val uiLanguage: StateFlow<String> = preferences.uiLanguageFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = "bn"
    )

    val adminLanguage: StateFlow<String> = preferences.adminLanguageFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = "bn"
    )

    val autoUserId: StateFlow<String> = preferences.autoUserIdFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = ""
    )

    private val localPremiumActive: StateFlow<Boolean> = combine(
        preferences.localPremiumActiveFlow,
        preferences.localPremiumExpiresAtFlow
    ) { active, expMillis ->
        active && (expMillis == 0L || expMillis > System.currentTimeMillis())
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = false
    )

    val userProfileState: StateFlow<UiState<UserProfile?>> = if (isAuthenticated && currentUserId != null) {
        repository.observeUserProfile(currentUserId)
            .map<UserProfile?, UiState<UserProfile?>> { profile ->
                if (profile != null) {
                    val isNewDay = profile.dailyUsageDate.isNotBlank() && profile.dailyUsageDate != todayKey
                    if (isNewDay) {
                        _localTrialSeconds.value = 0L
                        lastSyncedSeconds = 0L
                    } else if (profile.trialSecondsUsed > _localTrialSeconds.value) {
                        _localTrialSeconds.value = profile.trialSecondsUsed
                        lastSyncedSeconds = profile.trialSecondsUsed
                    } else if (profile.trialSecondsUsed == 0L && lastSyncedSeconds > 0L) {
                        _localTrialSeconds.value = 0L
                        lastSyncedSeconds = 0L
                    }
                }
                UiState.Success(profile)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Error observing user profile", root)
                emit(UiState.Error(root.message ?: "प्रोफ़ाइल लोड करने में त्रुटि हुई।"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )
    } else {
        flowOf<UiState<UserProfile?>>(UiState.Success(null)).stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Success(null)
        )
    }

    /**
     * Always observes publicConfig/main so server shutdown, buy URL, owner details,
     * daily trial minutes, announcements, and games sync in real time to ALL devices!
     * When signed in, also merges authenticated appConfig/main (cloud ElevenLabs key).
     */
    val appConfig: StateFlow<AppConfig> = if (isAuthenticated) {
        combine(
            repository.observePublicAppConfig(),
            repository.observeAppConfig().catch { emit(AppConfig()) }
        ) { pub, authCfg ->
            if (authCfg.updatedByUid.isNotBlank()) authCfg else pub
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = AppConfig()
        )
    } else {
        repository.observePublicAppConfig().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = AppConfig()
        )
    }

    val messagesState: StateFlow<UiState<List<ChatMessage>>> = if (isAuthenticated && currentUserId != null) {
        repository.observeMessages(currentUserId)
            .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Error observing chat messages", root)
                emit(UiState.Error(root.message ?: "चैट हिस्ट्री लोड करने में त्रुटि हुई।"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )
    } else {
        preferences.localChatMessagesFlow
            .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Success(emptyList())
            )
    }

    val accessStatus: StateFlow<AccessStatus> = combine(
        isAdmin,
        userProfileState,
        appConfig,
        combine(_localTrialSeconds, localPremiumActive, deviceSessionState) { sec, pro, dev ->
            Triple(sec, pro, dev)
        }
    ) { admin, profileState, config, localTriple ->
        val (localSeconds, localPro, deviceSession) = localTriple
        val profile = (profileState as? UiState.Success)?.data
        val totalSeconds = (config.freeTrialMinutes.coerceIn(1L, 120L)) * 60L
        val effectiveProfileUsed = if (profile != null && profile.dailyUsageDate == todayKey) {
            profile.trialSecondsUsed
        } else {
            0L
        }
        val used = maxOf(localSeconds, effectiveProfileUsed)
        val remaining = (totalSeconds - used).coerceAtLeast(0L)
        val premium = (profile?.isPremiumCurrentlyValid() == true) ||
            (deviceSession?.isPremiumCurrentlyValid() == true) ||
            localPro
        val banned = (profile?.banned == true || deviceSession?.banned == true) && !admin
        val shutdown = config.serverShutdown && !admin
        val expired = !admin && !premium && !banned && !shutdown && (!isAuthenticated || profile != null) && remaining <= 0L

        AccessStatus(
            isAdmin = admin,
            isPremium = premium,
            isBanned = banned,
            isServerShutdown = shutdown,
            serverShutdownMessage = config.serverShutdownMessage,
            trialTotalSeconds = totalSeconds,
            trialSecondsUsed = used,
            remainingSeconds = remaining,
            isTrialExpired = expired
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = AccessStatus()
    )

    init {
        viewModelScope.launch {
            if (!isAuthenticated) {
                combine(
                    preferences.localTrialSecondsFlow,
                    preferences.localDailyDateFlow
                ) { savedSec, savedDate -> savedSec to savedDate }
                    .collect { (savedSec, savedDate) ->
                        if (savedDate.isNotBlank() && savedDate != todayKey) {
                            _localTrialSeconds.value = 0L
                            preferences.setLocalTrialSeconds(0L, todayKey)
                        } else if (savedSec > _localTrialSeconds.value) {
                            _localTrialSeconds.value = savedSec
                        }
                    }
            }
        }
        // Sync Admin-configured ElevenLabs API key (without overriding each phone's own chosen female voice!)
        viewModelScope.launch {
            appConfig.collect { cfg ->
                if (cfg.cloudElevenLabsApiKey.isNotBlank()) {
                    preferences.saveElevenLabsConfig(cfg.cloudElevenLabsApiKey, "")
                }
            }
        }
        viewModelScope.launch {
            val user = Firebase.auth.currentUser
            if (user != null && currentUserId != null && user.uid == currentUserId) {
                val adminOk = repository.checkIsAdmin(user)
                _isAdmin.value = adminOk
                preferences.setVerifiedAdminUid(if (adminOk) user.uid else "")
            } else {
                preferences.setVerifiedAdminUid("")
            }
        }
        startTrialCountdownTicker()
    }

    private fun startTrialCountdownTicker() {
        viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                val status = accessStatus.value
                val ready = if (isAuthenticated) {
                    (userProfileState.value as? UiState.Success)?.data != null
                } else {
                    true
                }
                if (!ready || status.isAdmin || status.isPremium || status.isBanned || status.isServerShutdown) {
                    continue
                }
                // PAUSE daily limit timer whenever user switches Voice OFF (Zara sleeps & limit does NOT drain!)
                if (!voiceFeatureActive.value) {
                    continue
                }
                if (status.remainingSeconds > 0L) {
                    val nextUsed = _localTrialSeconds.value + 1L
                    _localTrialSeconds.value = nextUsed
                    val hitExpiry = nextUsed >= status.trialTotalSeconds
                    if (hitExpiry || lastSyncedSeconds < 0L || (nextUsed - lastSyncedSeconds) >= 10L) {
                        lastSyncedSeconds = nextUsed
                        if (isAuthenticated && currentUserId != null) {
                            repository.updateUserTelemetry(
                                uid = currentUserId,
                                trialSecondsUsed = nextUsed,
                                dailyUsageDate = todayKey
                            )
                        } else {
                            preferences.setLocalTrialSeconds(nextUsed, todayKey)
                        }
                    }
                }
            }
        }
    }

    fun registerUserSession(deviceModel: String, locationText: String) {
        if (!isAuthenticated || currentUserId == null) return
        viewModelScope.launch {
            val user = Firebase.auth.currentUser ?: return@launch
            if (user.uid != currentUserId) return@launch
            repository.ensureUserProfile(
                user = user,
                deviceModel = deviceModel,
                locationText = locationText
            )
            val adminOk = repository.checkIsAdmin(user)
            _isAdmin.value = adminOk
            preferences.setVerifiedAdminUid(if (adminOk) user.uid else "")
        }
    }

    fun updateLiveLocation(deviceModel: String, locationText: String) {
        viewModelScope.launch {
            if (accessStatus.value.isBanned) return@launch
            if (isAuthenticated && currentUserId != null) {
                repository.updateUserTelemetry(
                    uid = currentUserId,
                    deviceModel = deviceModel,
                    locationText = locationText
                )
            }
            val sessionId = preferences.ensureInstallSessionId()
            val savedKey = runCatching { preferences.userGeminiApiKeyFlow.first().trim() }
                .getOrDefault(userGeminiApiKey.value)
            val chosenName = userDisplayName.value.ifBlank {
                Firebase.auth.currentUser?.displayName?.takeIf { it.isNotBlank() }
                    ?: DeviceTelemetryHelper.getDeviceModelName()
            }
            repository.upsertDeviceSession(
                deviceId = stableDeviceId,
                installSessionId = sessionId,
                displayName = chosenName,
                phoneModel = DeviceTelemetryHelper.getDeviceModelName(),
                locationText = locationText,
                hasGeminiKey = savedKey.isNotBlank()
            )
        }
    }

    fun registerGeminiKeyDeviceSession(
        displayName: String,
        geminiKey: String,
        locationText: String,
        selectedVoice: String = "Nanachan - Alluring"
    ) {
        viewModelScope.launch {
            val autoId = preferences.ensureAutoUserId()
            val sessionId = preferences.ensureInstallSessionId()
            val phoneName = DeviceTelemetryHelper.getDeviceModelName()
            val cleanName = displayName.trim().ifBlank { "$phoneName ($autoId)" }
            preferences.saveUserDisplayName(cleanName)
            repository.upsertDeviceSession(
                deviceId = stableDeviceId,
                installSessionId = sessionId,
                displayName = cleanName,
                phoneModel = phoneName,
                locationText = locationText,
                selectedVoice = selectedVoice,
                hasGeminiKey = geminiKey.isNotBlank()
            )
        }
    }

    fun updateSelectedVoice(voiceLabel: String) {
        viewModelScope.launch {
            if (accessStatus.value.isBanned) return@launch
            if (isAuthenticated && currentUserId != null) {
                repository.updateUserTelemetry(
                    uid = currentUserId,
                    selectedVoice = voiceLabel
                )
            }
        }
    }

    fun toggleAutoSpeak(enabled: Boolean) {
        viewModelScope.launch { preferences.setAutoSpeakHindi(enabled) }
    }

    fun toggleAutoRemember(enabled: Boolean) {
        viewModelScope.launch { preferences.setAutoRemember(enabled) }
    }

    fun setGirlfriendMode(enabled: Boolean) {
        viewModelScope.launch { preferences.setGirlfriendMode(enabled) }
    }

    fun setAppLanguage(langCode: String) {
        viewModelScope.launch { preferences.setAppLanguage(langCode) }
    }

    fun setUiLanguage(langCode: String) {
        viewModelScope.launch { preferences.setUiLanguage(langCode) }
    }

    fun setAdminLanguage(langCode: String) {
        viewModelScope.launch { preferences.setAdminLanguage(langCode) }
    }

    fun ensureAutoUserIdForKey() {
        viewModelScope.launch { preferences.ensureAutoUserId() }
    }

    fun setVoiceGuardianEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setVoiceGuardianEnabled(enabled) }
    }

    fun saveVoiceGuardianProfile(profileJson: String) {
        viewModelScope.launch { preferences.saveVoiceGuardianProfile(profileJson) }
    }

    fun setVoiceGuardianSensitivity(level: String) {
        viewModelScope.launch { preferences.setVoiceGuardianSensitivity(level) }
    }

    fun setFloatingOverlayEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setFloatingOverlayEnabled(enabled) }
    }

    fun setAutonomousCharacter(enabled: Boolean) {
        viewModelScope.launch { preferences.setAutonomousCharacter(enabled) }
    }

    fun setVoiceFeatureActive(enabled: Boolean) {
        viewModelScope.launch { preferences.setVoiceFeatureActive(enabled) }
    }

    fun setAlwaysActive24x7(enabled: Boolean) {
        viewModelScope.launch { preferences.setAlwaysActive24x7(enabled) }
    }

    fun setNotificationReaderEnabled(enabled: Boolean) {
        if (!_isAdmin.value) return
        viewModelScope.launch { preferences.setNotificationReaderEnabled(enabled) }
    }

    fun setCallScreeningEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setCallScreeningEnabled(enabled) }
    }

    fun setCallScreeningBlockUnknown(enabled: Boolean) {
        viewModelScope.launch { preferences.setCallScreeningBlockUnknown(enabled) }
    }

    fun setCallScreeningVipNumbers(rawNumbers: String) {
        viewModelScope.launch { preferences.setCallScreeningVipNumbers(rawNumbers) }
    }

    fun addMemory(memory: String) {
        viewModelScope.launch { preferences.addLocalMemory(memory) }
    }

    fun deleteMemory(memory: String) {
        viewModelScope.launch { preferences.deleteLocalMemory(memory) }
    }

    fun recordDeviceCommandExchange(userText: String, zaraReply: String) {
        viewModelScope.launch {
            saveMessage("user", userText)
            saveMessage("zara", zaraReply)
        }
    }

    fun clearAiError() {
        _aiError.value = null
    }

    fun clearCodeStatus() {
        _codeStatusMessage.value = null
    }

    private suspend fun saveMessage(sender: String, content: String) {
        if (isAuthenticated && currentUserId != null) {
            repository.saveChatMessage(currentUserId, sender, content)
        } else {
            preferences.appendLocalChatMessage(sender, content)
        }
    }

    fun sendMessage(
        rawPrompt: String,
        languageCode: String = appLanguage.value,
        gfMode: Boolean = girlfriendMode.value,
        onReplyReady: (String) -> Unit
    ) {
        val prompt = rawPrompt.trim()
        if (prompt.isEmpty() || _isGenerating.value) return
        val status = accessStatus.value
        if (status.isBanned || status.isTrialExpired || status.isServerShutdown) return

        viewModelScope.launch {
            _isGenerating.value = true
            _aiError.value = null
            _streamingReply.value = ""

            if (autoRemember.value) {
                val lower = prompt.lowercase()
                if (lower.contains("mera naam") || lower.contains("yaad rakhna") || lower.contains("mujhe pasand") || lower.contains("मेरा नाम") || lower.contains("আমার নাম")) {
                    preferences.addLocalMemory(prompt)
                }
            }

            val existingMessages = (messagesState.value as? UiState.Success)?.data.orEmpty()
            saveMessage("user", prompt)

            val memoriesContext = memories.value.take(5).joinToString("; ")
            val enrichedPrompt = if (memoriesContext.isNotBlank()) {
                "[यूज़र के बारे में यादें: $memoriesContext]\nयूज़र का सवाल: $prompt"
            } else {
                prompt
            }

            // Instant Seamless Offline Mode ONLY when there is genuinely no internet!
            val onlineBeforeSend = com.example.data.ZaraOfflineBrain.isInternetAvailable(appContext)
            val activeUserGeminiKey = runCatching { preferences.userGeminiApiKeyFlow.first().trim() }
                .getOrDefault(userGeminiApiKey.value.trim())
            val hasPersonalKey = activeUserGeminiKey.length >= 16
            if (!onlineBeforeSend) {
                val offlineReply = com.example.data.ZaraOfflineBrain.generateOfflineReply(
                    context = appContext,
                    rawPrompt = prompt,
                    languageCode = languageCode,
                    girlfriendMode = gfMode,
                    isDeviceOnline = false,
                    hasUserGeminiKey = hasPersonalKey
                )
                saveMessage("zara", offlineReply)
                onReplyReady(offlineReply)
                _streamingReply.value = null
                _isGenerating.value = false
                return@launch
            }

            try {
                val reply = aiEngine.streamReply(
                    historyMessages = existingMessages,
                    userPrompt = enrichedPrompt,
                    userApiKey = activeUserGeminiKey,
                    languageCode = languageCode,
                    girlfriendMode = gfMode,
                    onChunk = { accumulated ->
                        _streamingReply.value = accumulated
                    }
                )
                if (reply.isNotBlank()) {
                    saveMessage("zara", reply)
                    onReplyReady(reply)
                } else {
                    val stillOnline = com.example.data.ZaraOfflineBrain.isInternetAvailable(appContext)
                    val fallback = com.example.data.ZaraOfflineBrain.generateOfflineReply(
                        context = appContext,
                        rawPrompt = prompt,
                        languageCode = languageCode,
                        girlfriendMode = gfMode,
                        isDeviceOnline = stillOnline,
                        hasUserGeminiKey = hasPersonalKey
                    )
                    saveMessage("zara", fallback)
                    onReplyReady(fallback)
                }
            } catch (e: TimeoutCancellationException) {
                Log.w(TAG, "Brsti Ai timed out; using seamless fallback", e)
                val stillOnline = com.example.data.ZaraOfflineBrain.isInternetAvailable(appContext)
                val fallback = com.example.data.ZaraOfflineBrain.generateOfflineReply(
                    context = appContext,
                    rawPrompt = prompt,
                    languageCode = languageCode,
                    girlfriendMode = gfMode,
                    isDeviceOnline = stillOnline,
                    hasUserGeminiKey = hasPersonalKey
                )
                saveMessage("zara", fallback)
                onReplyReady(fallback)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Brsti Ai generation failed; using seamless fallback", e)
                val stillOnline = com.example.data.ZaraOfflineBrain.isInternetAvailable(appContext)
                val fallback = com.example.data.ZaraOfflineBrain.generateOfflineReply(
                    context = appContext,
                    rawPrompt = prompt,
                    languageCode = languageCode,
                    girlfriendMode = gfMode,
                    isDeviceOnline = stillOnline,
                    hasUserGeminiKey = hasPersonalKey
                )
                saveMessage("zara", fallback)
                onReplyReady(fallback)
            } finally {
                _streamingReply.value = null
                _isGenerating.value = false
            }
        }
    }

    fun analyzeScannedImage(
        context: Context,
        uri: Uri,
        languageCode: String = appLanguage.value,
        gfMode: Boolean = girlfriendMode.value,
        onReplyReady: (String) -> Unit
    ) {
        if (_isGenerating.value) return
        val status = accessStatus.value
        if (status.isBanned || status.isTrialExpired || status.isServerShutdown) return

        viewModelScope.launch {
            _isGenerating.value = true
            _aiError.value = null
            _streamingReply.value = "तस्वीर देख रही हूँ..."
            saveMessage("user", "📷 [Brsti Vision स्कैन की गई फोटो]")

            try {
                val bitmap = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream)
                    }
                }
                if (bitmap == null) {
                    _aiError.value = "तस्वीर लोड नहीं हो सकी।"
                    return@launch
                }
                val activeUserGeminiKey = runCatching { preferences.userGeminiApiKeyFlow.first().trim() }
                    .getOrDefault(userGeminiApiKey.value.trim())
                val reply = aiEngine.analyzeImage(
                    bitmap = bitmap,
                    languageCode = languageCode,
                    girlfriendMode = gfMode,
                    userApiKey = activeUserGeminiKey
                )
                if (reply.isNotBlank()) {
                    saveMessage("zara", reply)
                    onReplyReady(reply)
                } else {
                    _aiError.value = "बृष्टि इस तस्वीर को पढ़ नहीं सकी।"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Brsti Vision failed", e)
                _aiError.value = e.localizedMessage ?: "फोटो स्कैन करने में त्रुटि हुई।"
            } finally {
                _streamingReply.value = null
                _isGenerating.value = false
            }
        }
    }

    fun analyzeLiveBitmap(
        bitmap: android.graphics.Bitmap,
        isScreenShare: Boolean,
        languageCode: String = appLanguage.value,
        gfMode: Boolean = girlfriendMode.value,
        onReplyReady: (String) -> Unit
    ) {
        if (_isGenerating.value) return
        val status = accessStatus.value
        if (status.isBanned || status.isTrialExpired || status.isServerShutdown) return

        viewModelScope.launch {
            _isGenerating.value = true
            _aiError.value = null
            _streamingReply.value = if (isScreenShare) "स्क्रीन देख रही हूँ..." else "तुम्हें देख रही हूँ..."

            val prompt = if (isScreenShare) {
                when (languageCode.lowercase()) {
                    "bn" -> "এটা ইউজারের লাইভ শেয়ার করা ফোনের স্ক্রিন। কী দেখা যাচ্ছে এবং কীভাবে সাহায্য করবে তা মিষ্টি মেয়েলি বাংলায় ২ বাক্যে বলো।"
                    "en" -> "This is the user's live shared phone screen during a video call. Describe what's on screen and help warmly in 2 short sentences."
                    else -> "यह यूज़र की लाइव शेयर की हुई फोन स्क्रीन है। स्क्रीन पर क्या दिख रहा है और क्या मदद करनी है, प्यारी लड़की की आवाज़ में 2 छोटे वाक्यों में बताओ।"
                }
            } else {
                when (languageCode.lowercase()) {
                    "bn" -> "এটা লাইভ ভিডিও কলের ক্যামেরা ভিউ। তুমি সামনে কী বা কাকে দেখছো তা মিষ্টি ও রোমান্টিক মেয়েলি বাংলায় ২ বাক্যে কমপ্লিমেন্ট বা উত্তর দাও।"
                    "en" -> "This is a live video call camera frame. React warmly and naturally to what you see in 2 short sentences."
                    else -> "यह लाइव वीडियो कॉल का कैमरा व्यू है। सामने क्या या कौन दिख रहा है, प्यारी और मीठी हिंदी में 2 छोटे वाक्यों में रिएक्ट करो।"
                }
            }

            try {
                val activeUserGeminiKey = runCatching { preferences.userGeminiApiKeyFlow.first().trim() }
                    .getOrDefault(userGeminiApiKey.value.trim())
                val reply = aiEngine.analyzeImage(
                    bitmap = bitmap,
                    languageCode = languageCode,
                    girlfriendMode = gfMode,
                    prompt = prompt,
                    userApiKey = activeUserGeminiKey
                )
                if (reply.isNotBlank()) {
                    saveMessage("zara", reply)
                    onReplyReady(reply)
                } else {
                    val fallback = when (languageCode.lowercase()) {
                        "bn" -> "একটু ঝাপসা লাগছে, আরেকবার ক্যামেরা বা স্ক্রিন দেখাও না!"
                        "en" -> "It looked a little blurry, show me once more!"
                        else -> "थोड़ा सा धुंधला लगा, एक बार फिर से दिखाओ ना!"
                    }
                    onReplyReady(fallback)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Live video call vision failed", e)
                val fallback = when (languageCode.lowercase()) {
                    "bn" -> "এখন একটু নেট স্লো, তবে আমি তোমার কথা স্পষ্ট শুনতে পাচ্ছি!"
                    "en" -> "Connection is a bit slow for video vision, but I can hear you clearly!"
                    else -> "अभी नेट थोड़ा स्लो है, लेकिन मैं तुम्हारी आवाज़ बिल्कुल साफ़ सुन रही हूँ!"
                }
                onReplyReady(fallback)
            } finally {
                _streamingReply.value = null
                _isGenerating.value = false
            }
        }
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            if (isAuthenticated && currentUserId != null) {
                repository.clearChatHistory(currentUserId)
            } else {
                preferences.clearLocalChatMessages()
            }
        }
    }

    fun redeemSixDigitCode(rawCode: String) {
        if (_codeRedeeming.value) return
        val cleaned = rawCode.filter { it.isDigit() }
        if (cleaned.length != 6) {
            _codeStatusMessage.value = "कृपया सही 6 अंकों का लाइसेंस कोड दर्ज करें।"
            return
        }
        viewModelScope.launch {
            _codeRedeeming.value = true
            _codeStatusMessage.value = null
            if (isAuthenticated && currentUserId != null) {
                val result = repository.redeemPromoCode(
                    uid = currentUserId,
                    email = currentUserEmail,
                    rawCode = cleaned
                )
                result.fold(
                    onSuccess = { code ->
                        preferences.setLocalPremiumActive(true)
                        _codeStatusMessage.value = "बधाई हो! कोड $code से Brsti Ai Pro सक्रिय हो गया है।"
                    },
                    onFailure = { error ->
                        _codeStatusMessage.value = error.message ?: "कोड वेरिफाई करने में समस्या आई।"
                    }
                )
            } else {
                // Zero-login verification against Admin-synced salted SHA-256 code hashes in publicConfig/main
                val activeHashes = parseHashSet(appConfig.value.activeCodeHashesJson)
                val inputHash = hashSixDigitPromoCode(cleaned)
                if (activeHashes.contains(inputHash)) {
                    preferences.setLocalPremiumActive(true)
                    _codeStatusMessage.value = "बधाई हो! कोड $cleaned से Brsti Ai Pro अनलॉक हो गया है।"
                } else {
                    _codeStatusMessage.value =
                        "यह 6-अंक का कोड अमान्य है या एडमिन द्वारा बनाया नहीं गया है। सही कोड डालें।"
                }
            }
            _codeRedeeming.value = false
        }
    }
}
