package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.domain.SeverityLevel
import com.example.ui.components.MicWaveformButton
import com.example.ui.theme.BrandPrimaryGradient
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LocalLiquidGlassConfig
import com.example.ui.theme.SeverityEmergencyDarkBg
import com.example.ui.theme.SeverityEmergencyLightBg
import com.example.ui.theme.SeverityEmergencyRed
import com.example.ui.theme.SeverityLowDarkBg
import com.example.ui.theme.SeverityLowGreen
import com.example.ui.theme.SeverityLowLightBg
import com.example.ui.theme.SeverityModerateAmber
import com.example.ui.theme.SeverityModerateDarkBg
import com.example.ui.theme.SeverityModerateLightBg
import com.example.viewmodel.AppRoute
import com.example.viewmodel.ChatTurn
import com.example.viewmodel.MyDoctorUiState
import com.example.voice.VoiceStatus

// Screen 1: Simple Login / Register Screen
@Composable
fun WelcomeScreen(
    uiState: MyDoctorUiState,
    onSetLanguage: (String) -> Unit,
    onGoogleSignIn: () -> Unit,
    onLoginWithContact: (String) -> String?,
    onSaveLocalProfile: (String, String) -> String?,
    onContinueGuest: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = uiState.strings
    var isRegisterMode by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var contact by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Minimal Header: App Icon + "My Doctor" (no subtitle) + Fixed-size EN/हिं toggle
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(BrandPrimaryGradient),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Filled.HealthAndSafety,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Text(
                            text = s.appName,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(width = 56.dp, height = 48.dp)
                            .clickable { onSetLanguage(if (s.isHindi) "en" else "hi") }
                            .testTag("welcome_lang_toggle"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 52.dp, height = 34.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (s.isHindi) "EN" else "हिं",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // Simple Login / Register Card
            item {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Clean 2-tab Login / Register switch
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = !isRegisterMode,
                                onClick = { isRegisterMode = false; formError = null },
                                label = {
                                    Text(
                                        text = if (s.isHindi) "लॉगिन" else "Login",
                                        modifier = Modifier.fillMaxWidth(),
                                        textAlign = TextAlign.Center
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("welcome_tab_login")
                            )
                            FilterChip(
                                selected = isRegisterMode,
                                onClick = { isRegisterMode = true; formError = null },
                                label = {
                                    Text(
                                        text = if (s.isHindi) "रजिस्टर" else "Register",
                                        modifier = Modifier.fillMaxWidth(),
                                        textAlign = TextAlign.Center
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("welcome_tab_register")
                            )
                        }

                        if (isRegisterMode) {
                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it; formError = null },
                                label = { Text(if (s.isHindi) "पूरा नाम" else "Full Name") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("welcome_name_input")
                            )
                        }

                        OutlinedTextField(
                            value = contact,
                            onValueChange = { contact = it; formError = null },
                            label = { Text(if (s.isHindi) "मोबाइल नंबर या ईमेल" else "Mobile Number or Email") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("welcome_contact_input")
                        )

                        if (formError != null) {
                            Text(
                                text = formError!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = SeverityEmergencyRed
                            )
                        }

                        Button(
                            onClick = {
                                formError = if (isRegisterMode) {
                                    onSaveLocalProfile(name, contact)
                                } else {
                                    onLoginWithContact(contact)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("welcome_local_save_btn")
                        ) {
                            Text(
                                text = if (isRegisterMode) {
                                    if (s.isHindi) "रजिस्टर करें" else "Register"
                                } else {
                                    if (s.isHindi) "लॉगिन करें" else "Login"
                                }
                            )
                        }

                        OutlinedButton(
                            onClick = onGoogleSignIn,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("welcome_google_signin_btn")
                        ) {
                            Text(s.continueGoogle)
                        }

                        if (uiState.authFeedbackMessage != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SeverityModerateLightBg,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = uiState.authFeedbackMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF5D3405),
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        TextButton(
                            onClick = onContinueGuest,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("welcome_skip_guest_btn")
                        ) {
                            Text(s.skipForNow, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

// Screen 2: Voice-First Home Screen
@Composable
fun VoiceHomeScreen(
    uiState: MyDoctorUiState,
    onMicClick: (Boolean) -> Unit,
    onStopVoice: () -> Unit,
    onCancelVoice: () -> Unit,
    onTogglePauseTts: () -> Unit,
    onRetryVoice: (Boolean) -> Unit,
    onToggleWakeWord: (Boolean) -> Unit,
    onSyncWakeWord: (Boolean, Boolean) -> Unit,
    onSubmitText: (String, Long?) -> Unit,
    onRequestClearChat: (Boolean) -> Unit,
    onConfirmClearChat: () -> Unit,
    onNavigate: (AppRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val s = uiState.strings
    val voice = uiState.voiceState
    var typedInput by remember { mutableStateOf("") }
    var editingTurnId by remember { mutableStateOf<Long?>(null) }
    var pendingPermAction by remember { mutableStateOf("mic") }

    val hasAudioPerm = {
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
    }

    val audioPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            if (pendingPermAction == "wake") {
                onToggleWakeWord(true)
                onSyncWakeWord(true, true)
            } else {
                onMicClick(true)
            }
        }
    }

    // Sync foreground "Hey Doctor" wake-word standby whenever Home is shown or setting changes
    LaunchedEffect(uiState.prefs.wakeWordEnabled) {
        onSyncWakeWord(true, hasAudioPerm())
    }

    val triggerMic = {
        if (hasAudioPerm()) {
            onMicClick(true)
        } else {
            pendingPermAction = "mic"
            audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .padding(horizontal = 16.dp)
        ) {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(top = 8.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Offline / Diagnostic Banner
                val diag = uiState.connectivityDiagnostic
                if (diag != null && !diag.hasActiveNetwork) {
                    item(key = "offline_banner") {
                        LiquidGlassCard(
                            cornerRadius = 16.dp,
                            tintOverride = SeverityModerateLightBg
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Outlined.WifiOff,
                                    contentDescription = null,
                                    tint = SeverityModerateAmber
                                )
                                Column {
                                    Text(
                                        s.offlineBannerTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color(0xFF4F2B04)
                                    )
                                    Text(
                                        s.offlineBannerBody,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF5D3405)
                                    )
                                }
                            }
                        }
                    }
                }

                // Voice Hero Card with MicWaveformButton + Live Transport Controls
                item(key = "voice_hero_card") {
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Voice status pill
                            val statusText = when (voice.status) {
                                VoiceStatus.IDLE -> when {
                                    voice.isWakeStandbyActive ->
                                        if (s.isHindi) "सुन रहा हूँ: 'हे डॉक्टर' बोलें या माइक दबाएं"
                                        else "Say \"Hey Doctor\" or tap mic to speak"
                                    else -> s.tapToSpeak
                                }
                                VoiceStatus.LISTENING -> if (voice.wakeDetectedRecently) {
                                    if (s.isHindi) "जी बोलिए — सुन रहा हूँ..." else "Hey Doctor heard — Listening..."
                                } else s.listeningNow
                                VoiceStatus.PROCESSING -> s.processingNow
                                VoiceStatus.SPEAKING -> s.speakingNow
                                VoiceStatus.ERROR -> voice.errorMessage ?: "Voice error"
                            }
                            Surface(
                                shape = CircleShape,
                                color = if (voice.status == VoiceStatus.ERROR) {
                                    SeverityEmergencyLightBg
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer
                                }
                            ) {
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (voice.status == VoiceStatus.ERROR) {
                                        SeverityEmergencyRed
                                    } else {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    },
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }

                            MicWaveformButton(
                                status = voice.status,
                                audioLevel = voice.audioLevel,
                                onClick = triggerMic
                            )

                            // Live partial transcript preview
                            if (voice.partialTranscript.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "\"${voice.partialTranscript}\"",
                                        style = MaterialTheme.typography.bodyMedium,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }

                            // Stop / Pause-Resume / Cancel / Retry Transport Controls
                            if (voice.status != VoiceStatus.IDLE || voice.isSpeakingPaused) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (voice.status == VoiceStatus.LISTENING) {
                                        OutlinedButton(onClick = onStopVoice, modifier = Modifier.testTag("voice_stop_btn")) {
                                            Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Stop")
                                        }
                                    }
                                    if (voice.status == VoiceStatus.SPEAKING || voice.isSpeakingPaused) {
                                        OutlinedButton(onClick = onTogglePauseTts, modifier = Modifier.testTag("voice_pause_resume_btn")) {
                                            Icon(
                                                if (voice.isSpeakingPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (voice.isSpeakingPaused) "Resume" else "Pause")
                                        }
                                    }
                                    if (voice.status == VoiceStatus.ERROR) {
                                        Button(
                                            onClick = { onRetryVoice(hasAudioPerm()) },
                                            modifier = Modifier.testTag("voice_retry_btn")
                                        ) {
                                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Retry")
                                        }
                                    }
                                    TextButton(onClick = onCancelVoice, modifier = Modifier.testTag("voice_cancel_btn")) {
                                        Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Cancel")
                                    }
                                }
                            }

                            // Foreground-only "Hey Doctor" toggle
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = s.heyDoctorLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Switch(
                                    checked = uiState.prefs.wakeWordEnabled,
                                    onCheckedChange = { enable ->
                                        if (enable && !hasAudioPerm()) {
                                            pendingPermAction = "wake"
                                            audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        } else {
                                            onToggleWakeWord(enable)
                                            onSyncWakeWord(true, hasAudioPerm())
                                        }
                                    },
                                    modifier = Modifier.testTag("home_hey_doctor_switch")
                                )
                            }
                        }
                    }
                }

                // Quick Action Shortcuts for Secondary Care Screens
                item(key = "quick_shortcuts") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickCareChip(s.symptomAssessment, Icons.Filled.MedicalServices, "quick_assessment") {
                            onNavigate(AppRoute.ASSESSMENT)
                        }
                        QuickCareChip(s.teleDoctors, Icons.Filled.LocalHospital, "quick_doctors") {
                            onNavigate(AppRoute.DOCTORS)
                        }
                        QuickCareChip(s.medicineGuide, Icons.Filled.Medication, "quick_medicines") {
                            onNavigate(AppRoute.MEDICINES)
                        }
                        QuickCareChip(s.clinicalSummary, Icons.Filled.Summarize, "quick_summary") {
                            onNavigate(AppRoute.SUMMARY)
                        }
                    }
                }

                // Destructive Clear Conversation Confirmation Card
                if (uiState.showClearChatConfirmation) {
                    item(key = "clear_chat_confirm") {
                        LiquidGlassCard(
                            cornerRadius = 18.dp,
                            tintOverride = SeverityEmergencyLightBg
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = s.confirmClearTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = SeverityEmergencyRed
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = onConfirmClearChat,
                                        colors = ButtonDefaults.buttonColors(containerColor = SeverityEmergencyRed),
                                        modifier = Modifier.testTag("confirm_clear_chat_yes")
                                    ) {
                                        Text("Yes, Clear")
                                    }
                                    OutlinedButton(onClick = { onRequestClearChat(false) }) {
                                        Text("Cancel")
                                    }
                                }
                            }
                        }
                    }
                }

                // Conversation History Header + Clear Trigger
                if (uiState.chatTurns.isNotEmpty()) {
                    item(key = "chat_header") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (s.isHindi) "बातचीत" else "Guidance Conversation",
                                style = MaterialTheme.typography.titleMedium
                            )
                            TextButton(
                                onClick = { onRequestClearChat(true) },
                                modifier = Modifier.testTag("request_clear_chat_btn")
                            ) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(s.clearChat)
                            }
                        }
                    }
                }

                val lastUserTurnId = uiState.chatTurns.lastOrNull { it.isUser }?.id
                items(uiState.chatTurns, key = { it.id }) { turn ->
                    ChatTurnCard(
                        turn = turn,
                        canEdit = turn.isUser && turn.id == lastUserTurnId,
                        isHindi = s.isHindi,
                        onEditClick = {
                            typedInput = turn.text
                            editingTurnId = turn.id
                        }
                    )
                }

                // Non-diagnostic safety disclaimer footer
                item(key = "home_disclaimer") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Outlined.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = s.disclaimer,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Persistent Typing Fallback Bar (supports Edit & Resend last turn!)
            LiquidGlassCard(
                cornerRadius = 20.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                    if (editingTurnId != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Editing last message",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            TextButton(onClick = { editingTurnId = null; typedInput = "" }) {
                                Text("Cancel Edit")
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = typedInput,
                            onValueChange = { typedInput = it },
                            placeholder = { Text(s.typeFallbackHint, maxLines = 1) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_typing_input")
                        )
                        IconButton(
                            onClick = {
                                if (typedInput.isNotBlank()) {
                                    onSubmitText(typedInput, editingTurnId)
                                    typedInput = ""
                                    editingTurnId = null
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(BrandPrimaryGradient)
                                .testTag("home_send_btn")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send health question",
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickCareChip(
    label: String,
    icon: ImageVector,
    tag: String,
    onClick: () -> Unit
) {
    LiquidGlassCard(
        cornerRadius = 16.dp,
        modifier = Modifier
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun ChatTurnCard(
    turn: ChatTurn,
    canEdit: Boolean,
    isHindi: Boolean,
    onEditClick: () -> Unit
) {
    val isDark = LocalLiquidGlassConfig.current.isDark
    val tint = when (turn.severity) {
        SeverityLevel.EMERGENCY -> if (isDark) SeverityEmergencyDarkBg else SeverityEmergencyLightBg
        SeverityLevel.MODERATE -> if (isDark) SeverityModerateDarkBg else SeverityModerateLightBg
        SeverityLevel.LOW -> if (isDark) SeverityLowDarkBg else SeverityLowLightBg
        null -> null
    }
    val badgeColor = when (turn.severity) {
        SeverityLevel.EMERGENCY -> SeverityEmergencyRed
        SeverityLevel.MODERATE -> SeverityModerateAmber
        SeverityLevel.LOW -> SeverityLowGreen
        null -> MaterialTheme.colorScheme.primary
    }

    LiquidGlassCard(
        cornerRadius = 18.dp,
        tintOverride = tint,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (turn.isUser) {
                        if (isHindi) "आप" else "You"
                    } else {
                        turn.severity?.let { if (isHindi) it.labelHi else it.labelEn } ?: "My Doctor"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = badgeColor
                )
                if (canEdit) {
                    IconButton(
                        onClick = onEditClick,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("edit_last_turn_btn")
                    ) {
                        Icon(
                            Icons.Filled.Edit,
                            contentDescription = "Edit and resend message",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
            Text(text = turn.text, style = MaterialTheme.typography.bodyMedium)
            if (!turn.citation.isNullOrBlank()) {
                Text(
                    text = turn.citation,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
