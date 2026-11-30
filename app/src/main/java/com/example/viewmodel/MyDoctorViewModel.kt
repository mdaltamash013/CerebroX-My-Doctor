package com.example.viewmodel

import android.app.Application
import androidx.activity.result.IntentSenderRequest
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ConnectivityDiagnostic
import com.example.data.GeolocationService
import com.example.data.LocationSettingsCheckResult
import com.example.data.MyDoctorAiRepository
import com.example.data.MyDoctorPreferencesRepository
import com.example.data.NearbyFacilitiesService
import com.example.data.PlaceholderMyDoctorAiRepository
import com.example.data.UserProfilePrefs
import com.example.data.local.EmergencyContactEntity
import com.example.data.local.LocalHealthRepository
import com.example.data.local.MyDoctorDatabase
import com.example.data.local.SupportRequestEntity
import com.example.data.local.SymptomAssessmentEntity
import com.example.data.local.WelfareAuditLogEntity
import com.example.data.local.WellnessCheckInEntity
import com.example.domain.HealthFacility
import com.example.domain.SafetyAssessment
import com.example.domain.SafetyRuleEngine
import com.example.domain.SafetyTestResult
import com.example.domain.SeverityLevel
import com.example.domain.VoiceCommandRouter
import com.example.domain.VoiceIntent
import com.example.localization.AppLocalization
import com.example.localization.AppStrings
import com.example.voice.VoiceEngineManager
import com.example.voice.VoiceEngineState
import com.example.voice.VoiceStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

enum class AppRoute(val routeId: String) {
    WELCOME("welcome"),
    HOME("home"),
    ASSESSMENT("assessment"),
    SOS("sos"),
    FACILITIES("facilities"),
    DOCTORS("doctors"),
    MEDICINES("medicines"),
    RECORDS("records"),
    SUMMARY("summary"),
    WELLNESS("wellness"),
    WELLNESS_SUPPORT("wellness_support"),
    WELLNESS_OFFICER("wellness_officer"),
    SETTINGS("settings"),
    ADMIN_SAFETY_TESTS("admin_safety_tests")
}

data class ChatTurn(
    val id: Long,
    val isUser: Boolean,
    val text: String,
    val severity: SeverityLevel? = null,
    val citation: String? = null,
    val isAiSamplePlaceholder: Boolean = false
)

data class LocationSnapshot(
    val isFetching: Boolean = false,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val accuracyMeters: Float? = null,
    val isHighAccuracy: Boolean = false,
    val needsPrecisePermissionUpgrade: Boolean = false,
    val pendingLocationResolution: IntentSenderRequest? = null,
    val resolvedAddress: String? = null,
    val statusNote: String = "Tap 'My GPS' for high-accuracy location or search your area below."
)

data class MyDoctorUiState(
    val isBooting: Boolean = true,
    val currentRoute: AppRoute = AppRoute.WELCOME,
    val backStack: List<AppRoute> = emptyList(),
    val prefs: UserProfilePrefs = UserProfilePrefs(),
    val strings: AppStrings = AppLocalization.english,
    val voiceState: VoiceEngineState = VoiceEngineState(),
    val chatTurns: List<ChatTurn> = emptyList(),
    val showClearChatConfirmation: Boolean = false,
    val emergencyReasonBanner: String? = null,
    val assessmentPrefillSymptoms: String = "",
    val selectedSummaryAssessment: SymptomAssessmentEntity? = null,
    // SQLite live lists
    val assessments: List<SymptomAssessmentEntity> = emptyList(),
    val emergencyContacts: List<EmergencyContactEntity> = emptyList(),
    val wellnessCheckIns: List<WellnessCheckInEntity> = emptyList(),
    val supportRequests: List<SupportRequestEntity> = emptyList(),
    val auditLogs: List<WelfareAuditLogEntity> = emptyList(),
    // Live Nearby Facilities (Google Places API primary + OpenStreetMap fallback)
    val liveNearbyFacilities: List<HealthFacility> = emptyList(),
    val isFetchingNearbyFacilities: Boolean = false,
    val nearbyFacilitiesStatus: String? = null,
    val nearbyFacilitiesSource: String? = null,
    // Location & Diagnostics
    val location: LocationSnapshot = LocationSnapshot(),
    val manualSosLandmark: String = "",
    val connectivityDiagnostic: ConnectivityDiagnostic? = null,
    val authFeedbackMessage: String? = null,
    // 6-Scenario Clinical Safety Runner
    val safetyTestResults: List<SafetyTestResult> = emptyList()
)

class MyDoctorViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val prefsRepo = MyDoctorPreferencesRepository(appContext)
    private val localRepo = LocalHealthRepository(MyDoctorDatabase.getInstance(appContext).myDoctorDao())
    private val aiRepo: MyDoctorAiRepository = PlaceholderMyDoctorAiRepository()
    private val voiceEngine = VoiceEngineManager(appContext) { finalText ->
        handleUserUtterance(finalText)
    }

    private val _uiState = MutableStateFlow(MyDoctorUiState())
    val uiState: StateFlow<MyDoctorUiState> = _uiState.asStateFlow()

    init {
        observeStateStreams()
        bootstrapSession()
    }

    private fun observeStateStreams() {
        viewModelScope.launch {
            voiceEngine.state.collect { vState ->
                _uiState.update { it.copy(voiceState = vState) }
            }
        }
        viewModelScope.launch {
            prefsRepo.prefsFlow.collect { prefs ->
                voiceEngine.updateSettings(
                    languageCode = prefs.languageCode,
                    muted = prefs.ttsMuted,
                    rate = prefs.ttsRate,
                    volume = prefs.ttsVolume
                )
                _uiState.update {
                    it.copy(
                        prefs = prefs,
                        strings = AppLocalization.forCode(prefs.languageCode)
                    )
                }
            }
        }
        viewModelScope.launch {
            localRepo.assessments.collect { list ->
                _uiState.update { state ->
                    val currentSummary = state.selectedSummaryAssessment
                        ?: list.firstOrNull()
                    state.copy(assessments = list, selectedSummaryAssessment = currentSummary)
                }
            }
        }
        viewModelScope.launch {
            localRepo.emergencyContacts.collect { list ->
                _uiState.update { it.copy(emergencyContacts = list) }
            }
        }
        viewModelScope.launch {
            localRepo.wellnessCheckIns.collect { list ->
                _uiState.update { it.copy(wellnessCheckIns = list) }
            }
        }
        viewModelScope.launch {
            localRepo.supportRequests.collect { list ->
                _uiState.update { it.copy(supportRequests = list) }
            }
        }
        viewModelScope.launch {
            localRepo.auditLogs.collect { list ->
                _uiState.update { it.copy(auditLogs = list) }
            }
        }
    }

    private fun bootstrapSession() {
        viewModelScope.launch {
            val saved = prefsRepo.prefsFlow.first()
            val startRoute = if (saved.onboardingDone) AppRoute.HOME else AppRoute.WELCOME
            val diag = aiRepo.runConnectivityDiagnostics(appContext)
            _uiState.update {
                it.copy(
                    isBooting = false,
                    currentRoute = startRoute,
                    prefs = saved,
                    strings = AppLocalization.forCode(saved.languageCode),
                    connectivityDiagnostic = diag
                )
            }
        }
    }

    // --- Navigation ---
    fun navigateTo(route: AppRoute, clearStack: Boolean = false) {
        _uiState.update { state ->
            if (state.currentRoute == route) return@update state
            val nextStack = if (clearStack) emptyList() else state.backStack + state.currentRoute
            state.copy(currentRoute = route, backStack = nextStack)
        }
    }

    fun navigateBack(): Boolean {
        val state = _uiState.value
        if (state.backStack.isNotEmpty()) {
            val previous = state.backStack.last()
            _uiState.update {
                it.copy(currentRoute = previous, backStack = it.backStack.dropLast(1))
            }
            return true
        }
        if (state.currentRoute != AppRoute.HOME && state.currentRoute != AppRoute.WELCOME) {
            _uiState.update { it.copy(currentRoute = AppRoute.HOME) }
            return true
        }
        return false
    }

    // --- Auth & Onboarding (Honest failure handling — never fakes Google Sign-In) ---
    fun attemptGoogleSignInHonest() {
        _uiState.update {
            it.copy(
                authFeedbackMessage = if (it.prefs.languageCode == "hi") {
                    "Google Sign-In के लिए Firebase Auth सक्षम होना आवश्यक है। कृपया नीचे ऑफ़लाइन प्रोफ़ाइल बनाएं या गेस्ट मोड चुनें।"
                } else {
                    "Google Sign-In requires Firebase Auth to be enabled for this build. Use Quick Offline Profile or Guest Mode below — we never fake sign-in."
                }
            )
        }
    }

    fun completeLocalProfileOnboarding(name: String, contact: String): String? {
        val cleanName = name.trim()
        val cleanContact = contact.trim()
        if (cleanName.length < 2) return "Please enter your name (at least 2 characters)."
        val isPhone = cleanContact.filter { it.isDigit() }.length >= 10
        val isEmail = cleanContact.contains("@") && cleanContact.contains(".")
        if (!isPhone && !isEmail) return "Enter a valid 10-digit mobile number or email address."

        viewModelScope.launch {
            prefsRepo.update {
                it.copy(
                    displayName = cleanName,
                    contactInfo = cleanContact,
                    authProvider = "local",
                    onboardingDone = true
                )
            }
            _uiState.update {
                it.copy(
                    authFeedbackMessage = null,
                    currentRoute = AppRoute.HOME,
                    backStack = emptyList()
                )
            }
        }
        return null
    }

    fun loginWithContact(contact: String): String? {
        val cleanContact = contact.trim()
        val isPhone = cleanContact.filter { it.isDigit() }.length >= 10
        val isEmail = cleanContact.contains("@") && cleanContact.contains(".")
        if (!isPhone && !isEmail) return "Enter a valid 10-digit mobile number or email address."

        viewModelScope.launch {
            prefsRepo.update { existing ->
                val resolvedName = existing.displayName.ifBlank {
                    if (isEmail) cleanContact.substringBefore("@").replaceFirstChar { it.uppercase() } else "User"
                }
                existing.copy(
                    displayName = resolvedName,
                    contactInfo = cleanContact,
                    authProvider = "local",
                    onboardingDone = true
                )
            }
            _uiState.update {
                it.copy(
                    authFeedbackMessage = null,
                    currentRoute = AppRoute.HOME,
                    backStack = emptyList()
                )
            }
        }
        return null
    }

    fun continueAsGuest() {
        viewModelScope.launch {
            prefsRepo.update {
                it.copy(
                    displayName = if (it.displayName.isBlank()) "Family Guest" else it.displayName,
                    authProvider = "guest",
                    onboardingDone = true
                )
            }
            _uiState.update {
                it.copy(
                    authFeedbackMessage = null,
                    currentRoute = AppRoute.HOME,
                    backStack = emptyList()
                )
            }
        }
    }

    fun signOutToWelcome() {
        voiceEngine.cancelAll()
        viewModelScope.launch {
            prefsRepo.update {
                it.copy(
                    onboardingDone = false,
                    displayName = "",
                    contactInfo = "",
                    authProvider = "guest"
                )
            }
            _uiState.update {
                it.copy(
                    currentRoute = AppRoute.WELCOME,
                    backStack = emptyList(),
                    chatTurns = emptyList(),
                    authFeedbackMessage = null
                )
            }
        }
    }

    // --- Voice Controls ---
    fun onMicButtonPressed(hasAudioPermission: Boolean) {
        when (_uiState.value.voiceState.status) {
            VoiceStatus.LISTENING -> voiceEngine.stopListening()
            VoiceStatus.SPEAKING -> voiceEngine.stopSpeaking()
            else -> {
                if (hasAudioPermission) {
                    voiceEngine.startListening()
                }
            }
        }
    }

    fun stopVoice() = voiceEngine.stopListening()
    fun cancelVoice() = voiceEngine.cancelAll()
    fun togglePauseResumeTts() = voiceEngine.togglePauseResumeSpeaking()
    fun retryVoice(hasAudioPermission: Boolean) {
        if (hasAudioPermission) voiceEngine.startListening()
    }

    fun pauseVoiceOnBackground() {
        voiceEngine.pauseForBackground()
    }

    fun syncWakeWordStandby(isHomeVisible: Boolean, hasAudioPermission: Boolean) {
        val shouldStandby = isHomeVisible && hasAudioPermission && _uiState.value.prefs.wakeWordEnabled
        voiceEngine.setWakeWordStandby(shouldStandby)
    }

    // --- Voice Command Router & Clinical Triage Loop ---
    fun handleUserUtterance(rawText: String, replacingLastTurnId: Long? = null) {
        val text = rawText.trim()
        if (text.isEmpty()) return

        val isHindi = _uiState.value.prefs.languageCode == "hi"
        val userTurn = ChatTurn(id = System.currentTimeMillis(), isUser = true, text = text)

        _uiState.update { state ->
            val baseList = if (replacingLastTurnId != null) {
                val idx = state.chatTurns.indexOfLast { it.id == replacingLastTurnId }
                if (idx >= 0) state.chatTurns.take(idx) else state.chatTurns
            } else {
                state.chatTurns
            }
            state.copy(
                chatTurns = baseList + userTurn,
                showClearChatConfirmation = false
            )
        }

        // Deterministic offline routing FIRST
        val routed = VoiceCommandRouter.route(text)
        val safety = routed.safetyAssessment

        // Tier 1: Deterministic Red-Flag Override -> Bypass AI & open SOS immediately!
        if (routed.intent == VoiceIntent.EMERGENCY_SOS) {
            val alertText = if (isHindi) {
                "${safety.headlineHi}\n${safety.guidanceHi}"
            } else {
                "${safety.headlineEn}\n${safety.guidanceEn}"
            }
            val botTurn = ChatTurn(
                id = System.currentTimeMillis() + 1,
                isUser = false,
                text = alertText,
                severity = SeverityLevel.EMERGENCY,
                citation = safety.citation
            )
            _uiState.update {
                it.copy(
                    chatTurns = it.chatTurns + botTurn,
                    emergencyReasonBanner = alertText
                )
            }
            voiceEngine.speak(alertText)
            navigateTo(AppRoute.SOS)
            return
        }

        // Tier 2 & Tier 4: Deterministic Screen Navigation Commands
        val targetRoute = when (routed.intent) {
            VoiceIntent.SYMPTOM_ASSESSMENT -> AppRoute.ASSESSMENT
            VoiceIntent.NEARBY_FACILITIES -> AppRoute.FACILITIES
            VoiceIntent.TELE_DOCTORS -> AppRoute.DOCTORS
            VoiceIntent.MEDICINE_GUIDE -> AppRoute.MEDICINES
            VoiceIntent.HEALTH_RECORDS -> AppRoute.RECORDS
            VoiceIntent.CLINICAL_SUMMARY -> AppRoute.SUMMARY
            VoiceIntent.MENTAL_WELLNESS -> AppRoute.WELLNESS
            VoiceIntent.SETTINGS -> AppRoute.SETTINGS
            else -> null
        }

        if (targetRoute != null) {
            val ack = if (isHindi) "खोल रहे हैं: ${targetRoute.name}" else "Opening ${targetRoute.name.lowercase().replace('_', ' ')}..."
            _uiState.update {
                it.copy(
                    assessmentPrefillSymptoms = if (targetRoute == AppRoute.ASSESSMENT) text else it.assessmentPrefillSymptoms,
                    chatTurns = it.chatTurns + ChatTurn(
                        id = System.currentTimeMillis() + 1,
                        isUser = false,
                        text = "$ack (${routed.routeReason})",
                        severity = SeverityLevel.LOW
                    )
                )
            }
            voiceEngine.speak(ack)
            navigateTo(targetRoute)
            return
        }

        // Tier 3: Symptom-protected clinical guidance via Offline Knowledge Base + AI Repository
        voiceEngine.markProcessing()
        viewModelScope.launch {
            val guidance = aiRepo.generateHealthGuidance(text, safety, isHindi)
            val botTurn = ChatTurn(
                id = System.currentTimeMillis() + 2,
                isUser = false,
                text = guidance.replyText,
                severity = safety.severity,
                citation = guidance.citation,
                isAiSamplePlaceholder = guidance.isAiSamplePlaceholder
            )
            _uiState.update { it.copy(chatTurns = it.chatTurns + botTurn) }
            voiceEngine.speak(guidance.replyText.substringBefore("\n\n["))
        }
    }

    fun requestClearChatConfirmation(show: Boolean) {
        _uiState.update { it.copy(showClearChatConfirmation = show) }
    }

    fun confirmClearChat() {
        voiceEngine.stopSpeaking()
        _uiState.update {
            it.copy(chatTurns = emptyList(), showClearChatConfirmation = false)
        }
    }

    // --- Structured Symptom Assessment ---
    fun submitStructuredAssessment(
        symptoms: String,
        durationDays: Int,
        severityScore: Int,
        ageGroup: String,
        selectedRedFlags: Set<String>
    ): SafetyAssessment {
        val eval = SafetyRuleEngine.evaluateStructured(
            symptomsText = symptoms,
            severityScore = severityScore,
            durationDays = durationDays,
            ageGroup = ageGroup,
            selectedRedFlags = selectedRedFlags
        )
        val isHindi = _uiState.value.prefs.languageCode == "hi"
        val headline = if (isHindi) eval.headlineHi else eval.headlineEn
        val guidance = if (isHindi) eval.guidanceHi else eval.guidanceEn
        val summary = "Symptoms: $symptoms | Duration: $durationDays day(s) | Severity: $severityScore/10 | Age: $ageGroup | Triage: ${eval.severity.labelEn}"

        viewModelScope.launch {
            val entity = SymptomAssessmentEntity(
                symptoms = symptoms.trim(),
                durationDays = durationDays,
                severityScore = severityScore,
                ageGroup = ageGroup,
                triageSeverity = eval.severity.name,
                redFlagTriggered = eval.redFlagTriggered,
                summaryText = summary,
                guidanceText = "$headline — $guidance"
            )
            val id = localRepo.saveAssessment(entity)
            _uiState.update {
                it.copy(
                    selectedSummaryAssessment = entity.copy(id = id),
                    emergencyReasonBanner = if (eval.redFlagTriggered) "$headline\n$guidance" else it.emergencyReasonBanner
                )
            }
            if (eval.redFlagTriggered) {
                navigateTo(AppRoute.SOS)
            }
        }
        return eval
    }

    fun openAssessmentSummary(entity: SymptomAssessmentEntity) {
        _uiState.update { it.copy(selectedSummaryAssessment = entity) }
        navigateTo(AppRoute.SUMMARY)
    }

    fun deleteAssessment(id: Long) {
        viewModelScope.launch { localRepo.deleteAssessment(id) }
    }

    // --- Emergency Contacts CRUD ---
    fun addEmergencyContact(name: String, phone: String, relationship: String): String? {
        if (name.trim().length < 2) return "Enter a valid contact name."
        val digits = phone.filter { it.isDigit() }
        if (digits.length < 3 || digits.length > 15) return "Enter a valid phone number."
        viewModelScope.launch {
            localRepo.saveEmergencyContact(name, phone, relationship)
        }
        return null
    }

    fun deleteEmergencyContact(id: Long) {
        viewModelScope.launch { localRepo.deleteEmergencyContact(id) }
    }

    // --- Honest GPS vs Manual Location ---
    fun updateManualSosLandmark(text: String) {
        _uiState.update { it.copy(manualSosLandmark = text) }
    }

    fun consumePendingLocationResolution() {
        _uiState.update {
            it.copy(location = it.location.copy(pendingLocationResolution = null))
        }
    }

    fun onLocationSettingsResolved(
        accepted: Boolean,
        hasFinePermission: Boolean,
        hasCoarsePermission: Boolean
    ) {
        consumePendingLocationResolution()
        if (accepted) {
            fetchLiveGpsLocation(
                hasFinePermission = hasFinePermission,
                hasCoarsePermission = hasCoarsePermission,
                skipSettingsCheck = true
            )
        } else {
            _uiState.update {
                it.copy(
                    location = it.location.copy(
                        isFetching = false,
                        statusNote = "High-Accuracy GPS was not enabled. Turn on Location or enter your city/area above."
                    )
                )
            }
        }
    }

    fun fetchLiveGpsLocation(
        hasFinePermission: Boolean,
        hasCoarsePermission: Boolean = hasFinePermission,
        skipSettingsCheck: Boolean = false
    ) {
        if (!hasFinePermission && !hasCoarsePermission) {
            _uiState.update {
                it.copy(
                    location = it.location.copy(
                        isFetching = false,
                        latitude = null,
                        longitude = null,
                        accuracyMeters = null,
                        isHighAccuracy = false,
                        needsPrecisePermissionUpgrade = false,
                        pendingLocationResolution = null,
                        statusNote = "Location permission denied. Grant Precise Location permission or search your city/area above."
                    )
                )
            }
            return
        }

        val needsPreciseUpgrade = !hasFinePermission && hasCoarsePermission

        _uiState.update {
            it.copy(
                location = it.location.copy(
                    isFetching = true,
                    needsPrecisePermissionUpgrade = needsPreciseUpgrade,
                    pendingLocationResolution = null,
                    statusNote = if (hasFinePermission) {
                        "Acquiring High-Accuracy GPS fix..."
                    } else {
                        "Acquiring approximate location (enable Precise Location for best accuracy)..."
                    }
                )
            )
        }

        viewModelScope.launch {
            // Check device High-Accuracy GPS settings and trigger native system resolution dialog if OFF
            if (!skipSettingsCheck && hasFinePermission) {
                when (val check = GeolocationService.checkHighAccuracySettings(appContext)) {
                    is LocationSettingsCheckResult.ResolutionRequired -> {
                        _uiState.update {
                            it.copy(
                                location = it.location.copy(
                                    isFetching = false,
                                    pendingLocationResolution = check.intentSenderRequest,
                                    statusNote = "Please enable High-Accuracy Location in the system prompt..."
                                )
                            )
                        }
                        return@launch
                    }
                    else -> Unit
                }
            }

            val fix = GeolocationService.acquireLocation(
                context = appContext,
                hasFinePermission = hasFinePermission,
                hasCoarsePermission = hasCoarsePermission
            )

            if (fix != null) {
                val addr = NearbyFacilitiesService.reverseGeocode(appContext, fix.latitude, fix.longitude)
                val displayLocation = addr ?: String.format(Locale.US, "%.5f, %.5f", fix.latitude, fix.longitude)
                val accuracyTag = fix.accuracyMeters?.let { " (±${it.toInt()}m)" }.orEmpty()
                val labelPrefix = if (fix.isHighAccuracy) "Precise GPS$accuracyTag" else "GPS$accuracyTag"
                _uiState.update {
                    it.copy(
                        location = LocationSnapshot(
                            isFetching = false,
                            latitude = fix.latitude,
                            longitude = fix.longitude,
                            accuracyMeters = fix.accuracyMeters,
                            isHighAccuracy = fix.isHighAccuracy,
                            needsPrecisePermissionUpgrade = needsPreciseUpgrade,
                            pendingLocationResolution = null,
                            resolvedAddress = displayLocation,
                            statusNote = "$labelPrefix • $displayLocation"
                        ),
                        manualSosLandmark = displayLocation
                    )
                }
                loadLiveNearbyFacilities(fix.latitude, fix.longitude)
            } else {
                val hint = if (!GeolocationService.isAnyDeviceLocationProviderEnabled(appContext)) {
                    "Device Location (GPS) is turned OFF. Turn on High-Accuracy Location in phone settings or search your city/area above."
                } else {
                    "Could not lock High-Accuracy GPS right now. Move near a window or search your city/area above."
                }
                _uiState.update {
                    it.copy(
                        location = it.location.copy(
                            isFetching = false,
                            needsPrecisePermissionUpgrade = needsPreciseUpgrade,
                            statusNote = hint
                        )
                    )
                }
            }
        }
    }

    fun loadLiveNearbyFacilities(lat: Double, lng: Double) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isFetchingNearbyFacilities = true,
                    liveNearbyFacilities = emptyList(),
                    nearbyFacilitiesStatus = "Finding all hospitals & clinics within 10 km..."
                )
            }
            val result = NearbyFacilitiesService.fetchNearbyFacilities(
                latitude = lat,
                longitude = lng,
                radiusMeters = NearbyFacilitiesService.DEFAULT_RADIUS_METERS
            )
            result.fold(
                onSuccess = { fetched ->
                    _uiState.update {
                        it.copy(
                            liveNearbyFacilities = fetched.facilities,
                            isFetchingNearbyFacilities = false,
                            nearbyFacilitiesSource = fetched.sourceLabel,
                            nearbyFacilitiesStatus = fetched.statusMessage
                        )
                    }
                },
                onFailure = {
                    _uiState.update {
                        it.copy(
                            liveNearbyFacilities = emptyList(),
                            isFetchingNearbyFacilities = false,
                            nearbyFacilitiesSource = null,
                            nearbyFacilitiesStatus = "Could not fetch nearby hospitals right now. Check internet and tap Retry or open Google Maps."
                        )
                    }
                }
            )
        }
    }

    fun searchNearbyFacilitiesByArea(areaQuery: String) {
        val clean = areaQuery.trim()
        if (clean.length < 2) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isFetchingNearbyFacilities = true,
                    liveNearbyFacilities = emptyList(),
                    location = it.location.copy(isFetching = true, statusNote = "Searching \"$clean\"..."),
                    nearbyFacilitiesStatus = "Finding all hospitals & clinics within 10 km of $clean..."
                )
            }
            val searchRes = NearbyFacilitiesService.searchFacilitiesByText(appContext, clean)
            searchRes.fold(
                onSuccess = { (coords, fetched) ->
                    _uiState.update {
                        it.copy(
                            liveNearbyFacilities = fetched.facilities,
                            isFetchingNearbyFacilities = false,
                            nearbyFacilitiesSource = fetched.sourceLabel,
                            nearbyFacilitiesStatus = fetched.statusMessage,
                            location = LocationSnapshot(
                                isFetching = false,
                                latitude = coords?.first,
                                longitude = coords?.second,
                                resolvedAddress = clean,
                                statusNote = if (coords != null) {
                                    "Location: $clean (${String.format(Locale.US, "%.4f, %.4f", coords.first, coords.second)})"
                                } else {
                                    "Location: $clean"
                                }
                            )
                        )
                    }
                },
                onFailure = {
                    _uiState.update {
                        it.copy(
                            liveNearbyFacilities = emptyList(),
                            isFetchingNearbyFacilities = false,
                            location = it.location.copy(
                                isFetching = false,
                                statusNote = "Could not locate \"$clean\". Check internet or tap 'Open in Google Maps'."
                            ),
                            nearbyFacilitiesStatus = "No hospitals found for \"$clean\". Try another area name or tap 'My GPS'."
                        )
                    }
                }
            )
        }
    }

    // --- Mental Wellness & Welfare Officer ---
    fun saveWellnessCheckIn(moodScore: Int, moodLabel: String, note: String) {
        viewModelScope.launch {
            localRepo.saveWellnessCheckIn(moodScore, moodLabel, note)
        }
    }

    fun submitSupportRequest(
        topic: String,
        urgency: String,
        preferredContact: String,
        note: String,
        consentGranted: Boolean
    ): String? {
        if (!consentGranted) return "Explicit voluntary consent is required before submitting."
        if (topic.trim().length < 3) return "Please enter a brief topic."
        viewModelScope.launch {
            localRepo.submitSupportRequest(topic, urgency, preferredContact, note, consentGranted)
        }
        return null
    }

    fun advanceSupportRequestStatus(id: Long, newStatus: String) {
        viewModelScope.launch {
            localRepo.advanceSupportStatus(id, newStatus)
        }
    }

    // --- Settings & Diagnostics ---
    fun setLanguage(code: String) {
        viewModelScope.launch { prefsRepo.update { it.copy(languageCode = code) } }
    }

    fun setDarkMode(dark: Boolean) {
        viewModelScope.launch { prefsRepo.update { it.copy(isDarkMode = dark) } }
    }

    fun setGlassBlurEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.update { it.copy(enableGlassBlur = enabled) } }
    }

    fun setTtsMuted(muted: Boolean) {
        viewModelScope.launch { prefsRepo.update { it.copy(ttsMuted = muted) } }
    }

    fun setTtsRate(rate: Float) {
        viewModelScope.launch { prefsRepo.update { it.copy(ttsRate = rate) } }
    }

    fun setTtsVolume(volume: Float) {
        viewModelScope.launch { prefsRepo.update { it.copy(ttsVolume = volume) } }
    }

    fun setWakeWordEnabled(enabled: Boolean) {
        if (!enabled) {
            voiceEngine.setWakeWordStandby(false)
        }
        viewModelScope.launch { prefsRepo.update { it.copy(wakeWordEnabled = enabled) } }
    }

    fun runConnectivityDiagnostic() {
        viewModelScope.launch {
            val diag = aiRepo.runConnectivityDiagnostics(appContext)
            _uiState.update { it.copy(connectivityDiagnostic = diag) }
        }
    }

    // --- Admin 6-Scenario Clinical Safety Test Runner ---
    fun runSixClinicalSafetyTests() {
        val results = SafetyRuleEngine.runAllSixScenarios()
        _uiState.update { it.copy(safetyTestResults = results) }
    }

    override fun onCleared() {
        voiceEngine.release()
        super.onCleared()
    }
}
