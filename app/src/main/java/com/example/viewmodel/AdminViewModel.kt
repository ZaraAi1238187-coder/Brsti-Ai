package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppConfig
import com.example.data.PromoCode
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.ZaraFirestoreRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val ADMIN_TAG = "AdminVM"

class AdminViewModel(
    private val repository: ZaraFirestoreRepository
) : ViewModel() {

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _lastGeneratedCode = MutableStateFlow<String?>(null)
    val lastGeneratedCode: StateFlow<String?> = _lastGeneratedCode.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    val usersState: StateFlow<UiState<List<UserProfile>>> = combine(
        repository.observeAllUsers().catch { emit(emptyList()) },
        repository.observeAllDeviceSessions().catch { emit(emptyList()) }
    ) { googleUsers, deviceSessions ->
        // Show all active/banned Gemini-Key devices + Google accounts sorted by most recent live activity!
        val deviceProfiles = deviceSessions
            .filter { it.hasGeminiKey || it.banned }
            .map { it.toUserProfile() }
        val combined = (deviceProfiles + googleUsers)
            .sortedByDescending { it.lastActiveAt?.toDate()?.time ?: it.updatedAt?.toDate()?.time ?: 0L }
        UiState.Success(combined) as UiState<List<UserProfile>>
    }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(ADMIN_TAG, "Error observing users list", root)
            emit(UiState.Error(root.message ?: "ইউজার লিস্ট লোড করা যায়নি।"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val promoCodesState: StateFlow<UiState<List<PromoCode>>> = repository.observeAllPromoCodes()
        .map<List<PromoCode>, UiState<List<PromoCode>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(ADMIN_TAG, "Error observing promo codes", root)
            emit(UiState.Error(root.message ?: "कोड लिस्ट लोड नहीं हो सकी।"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val appConfig: StateFlow<AppConfig> = repository.observeAppConfig()
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(AppConfig())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = AppConfig()
        )

    fun clearMessage() {
        _actionMessage.value = null
    }

    fun giftUserPremium(user: UserProfile, active: Boolean, durationDays: Int = 0) {
        viewModelScope.launch {
            repository.adminGiftUserPremium(user.userId, active, durationDays).fold(
                onSuccess = {
                    _actionMessage.value = if (!active) {
                        "${user.displayName} का Premium हटाया गया।"
                    } else if (durationDays <= 0) {
                        "${user.displayName} को Lifetime Premium गिफ्ट किया गया!"
                    } else {
                        "${user.displayName} को $durationDays दिनों का Premium गिफ्ट किया गया!"
                    }
                },
                onFailure = { e ->
                    _actionMessage.value = e.localizedMessage ?: "Premium अपडेट विफल रहा।"
                }
            )
        }
    }

    fun toggleUserBanned(user: UserProfile) {
        viewModelScope.launch {
            val nextState = !user.banned
            repository.adminSetUserBanned(user.userId, nextState).fold(
                onSuccess = {
                    _actionMessage.value = if (nextState) {
                        "${user.displayName} को बैन कर दिया गया।"
                    } else {
                        "${user.displayName} को अनबैन किया गया।"
                    }
                },
                onFailure = { e ->
                    _actionMessage.value = e.localizedMessage ?: "बैन स्टेटस अपडेट विफल रहा।"
                }
            )
        }
    }

    fun resetUserTrial(user: UserProfile) {
        viewModelScope.launch {
            repository.adminResetUserTrial(user.userId).fold(
                onSuccess = {
                    _actionMessage.value = "${user.displayName} এর ডেইলি ট্রায়াল রিসেট হয়েছে।"
                },
                onFailure = { e ->
                    _actionMessage.value = e.localizedMessage ?: "ট্রায়াল রিসেট ব্যর্থ হয়েছে।"
                }
            )
        }
    }

    fun deleteUserOrDevice(user: UserProfile) {
        viewModelScope.launch {
            repository.adminDeleteUserOrDevice(user.userId).fold(
                onSuccess = {
                    _actionMessage.value = "${user.displayName} ইউজার লিস্ট থেকে ডিলিট করা হয়েছে।"
                },
                onFailure = { e ->
                    _actionMessage.value = e.localizedMessage ?: "ডিলিট করা যায়নি।"
                }
            )
        }
    }

    fun pruneInactiveDevices() {
        viewModelScope.launch {
            repository.adminPruneInactiveDevices().fold(
                onSuccess = { count ->
                    _actionMessage.value = if (count > 0) {
                        "$count টি ইনঅ্যাক্টিভ/ক্লিয়ার-ডেটা ডিভাইস লিস্ট থেকে মুছে ফেলা হয়েছে।"
                    } else {
                        "সব ডিভাইস বর্তমানে অ্যাক্টিভ আছে।"
                    }
                },
                onFailure = { e ->
                    _actionMessage.value = e.localizedMessage ?: "ক্লিনআপ ব্যর্থ হয়েছে।"
                }
            )
        }
    }

    fun generateSixDigitCode(note: String) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.adminGeneratePromoCode(note).fold(
                onSuccess = { code ->
                    _lastGeneratedCode.value = code
                    _actionMessage.value = "नया 6 अंकों का कोड तैयार है: $code"
                },
                onFailure = { e ->
                    _actionMessage.value = e.localizedMessage ?: "कोड जनरेट करने में त्रुटि हुई।"
                }
            )
            _isBusy.value = false
        }
    }

    fun deletePromoCode(code: String) {
        viewModelScope.launch {
            repository.adminDeletePromoCode(code).fold(
                onSuccess = { _actionMessage.value = "कोड $code हटाया गया।" },
                onFailure = { e -> _actionMessage.value = e.localizedMessage ?: "कोड हटाने में त्रुटि।" }
            )
        }
    }

    fun saveFullAppConfig(config: AppConfig, successMsg: String = "सभी सेटिंग्स सभी फ़ोन पर लाइव अपडेट हो गईं!") {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.adminSaveFullConfig(config).fold(
                onSuccess = {
                    _actionMessage.value = successMsg
                },
                onFailure = { e ->
                    _actionMessage.value = e.message ?: "सेटिंग्स सेव करने में त्रुटि हुई।"
                }
            )
            _isBusy.value = false
        }
    }
}
