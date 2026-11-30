package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.domain.SafetyAssessment
import com.example.domain.SafetyRuleEngine
import com.example.domain.SeverityLevel
import com.example.ui.IntentHelpers
import com.example.ui.theme.EmergencySosGradient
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
import com.example.viewmodel.MyDoctorUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

// Screen 3: Structured Symptom Assessment Screen
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AssessmentScreen(
    uiState: MyDoctorUiState,
    onSubmitAssessment: (String, Int, Int, String, Set<String>) -> SafetyAssessment,
    onNavigate: (AppRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    val isHindi = uiState.strings.isHindi
    var symptoms by remember(uiState.assessmentPrefillSymptoms) {
        mutableStateOf(uiState.assessmentPrefillSymptoms)
    }
    var durationDays by remember { mutableIntStateOf(1) }
    var severitySlider by remember { mutableFloatStateOf(4f) }
    var selectedAgeGroup by remember { mutableStateOf("Adult (18–60)") }
    var selectedRedFlags by remember { mutableStateOf(setOf<String>()) }
    var lastResult by remember { mutableStateOf<SafetyAssessment?>(null) }

    val ageGroups = listOf("Infant (<1 yr)", "Child (1–17)", "Adult (18–60)", "Senior (60+)")
    val redFlagOptions = listOf(
        "Chest pain / pressure",
        "Severe breathing difficulty",
        "Face droop / slurred speech",
        "Uncontrolled bleeding or fainting"
    )

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = if (isHindi) "व्यवस्थित लक्षण जांच" else "Structured Symptom Assessment",
                    style = MaterialTheme.typography.headlineMedium
                )
            }

            item {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = symptoms,
                            onValueChange = { symptoms = it },
                            label = { Text(if (isHindi) "मुख्य लक्षण लिखें" else "Describe primary symptoms") },
                            placeholder = { Text("e.g. Fever, body ache, sore throat") },
                            minLines = 2,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("assessment_symptoms_input")
                        )

                        Text("Age Group", style = MaterialTheme.typography.titleSmall)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ageGroups.forEach { group ->
                                FilterChip(
                                    selected = selectedAgeGroup == group,
                                    onClick = { selectedAgeGroup = group },
                                    label = { Text(group) }
                                )
                            }
                        }

                        Text("Duration: $durationDays day(s)", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(1, 2, 3, 5, 7).forEach { days ->
                                FilterChip(
                                    selected = durationDays == days,
                                    onClick = { durationDays = days },
                                    label = { Text("${days}d") }
                                )
                            }
                        }

                        Text("Severity: ${severitySlider.roundToInt()} / 10", style = MaterialTheme.typography.titleSmall)
                        Slider(
                            value = severitySlider,
                            onValueChange = { severitySlider = it },
                            valueRange = 1f..10f,
                            steps = 8,
                            modifier = Modifier.testTag("assessment_severity_slider")
                        )
                    }
                }
            }

            // Red-flag emergency checklist
            item {
                val isDark = LocalLiquidGlassConfig.current.isDark
                LiquidGlassCard(
                    tintOverride = if (isDark) SeverityEmergencyDarkBg else SeverityEmergencyLightBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Emergency Red-Flag Checklist (Instant SOS Override)",
                            style = MaterialTheme.typography.titleSmall,
                            color = SeverityEmergencyRed
                        )
                        redFlagOptions.forEach { flag ->
                            val checked = flag in selectedRedFlags
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedRedFlags = if (checked) selectedRedFlags - flag else selectedRedFlags + flag
                                    },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = {
                                        selectedRedFlags = if (it) selectedRedFlags + flag else selectedRedFlags - flag
                                    }
                                )
                                Text(flag, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = {
                        val query = symptoms.ifBlank { "General checkup" }
                        lastResult = onSubmitAssessment(
                            query,
                            durationDays,
                            severitySlider.roundToInt(),
                            selectedAgeGroup,
                            selectedRedFlags
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("assessment_submit_btn")
                ) {
                    Text(if (isHindi) "जांच पूरी करें और सेव करें" else "Run Triage & Save Record")
                }
            }

            if (lastResult != null) {
                item {
                    val res = lastResult!!
                    val isDark = LocalLiquidGlassConfig.current.isDark
                    val bg = when (res.severity) {
                        SeverityLevel.EMERGENCY -> if (isDark) SeverityEmergencyDarkBg else SeverityEmergencyLightBg
                        SeverityLevel.MODERATE -> if (isDark) SeverityModerateDarkBg else SeverityModerateLightBg
                        SeverityLevel.LOW -> if (isDark) SeverityLowDarkBg else SeverityLowLightBg
                    }
                    val accent = when (res.severity) {
                        SeverityLevel.EMERGENCY -> SeverityEmergencyRed
                        SeverityLevel.MODERATE -> SeverityModerateAmber
                        SeverityLevel.LOW -> SeverityLowGreen
                    }
                    LiquidGlassCard(tintOverride = bg, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (isHindi) res.headlineHi else res.headlineEn,
                                style = MaterialTheme.typography.titleMedium,
                                color = accent
                            )
                            Text(
                                text = if (isHindi) res.guidanceHi else res.guidanceEn,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            OutlinedButton(
                                onClick = { onNavigate(AppRoute.SUMMARY) },
                                modifier = Modifier.testTag("assessment_view_summary_btn")
                            ) {
                                Text("Open Shareable Clinical Summary")
                            }
                        }
                    }
                }
            }
        }
    }
}

// Screen 4: Emergency SOS Screen (Zero Fabricated Coordinates Guarantee)
@Composable
fun EmergencySosScreen(
    uiState: MyDoctorUiState,
    onFetchGps: (Boolean, Boolean) -> Unit,
    onLocationResolutionResult: (Boolean, Boolean, Boolean) -> Unit,
    onConsumeLocationResolution: () -> Unit,
    onManualLandmarkChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val s = uiState.strings
    val isDark = LocalLiquidGlassConfig.current.isDark

    val hasFinePerm = {
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    }
    val hasCoarsePerm = {
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    }

    val locationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val fine = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarse = perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        onFetchGps(fine, coarse)
    }

    val gpsSettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val accepted = result.resultCode == Activity.RESULT_OK
        onLocationResolutionResult(accepted, hasFinePerm(), hasCoarsePerm())
    }

    LaunchedEffect(uiState.location.pendingLocationResolution) {
        val pending = uiState.location.pendingLocationResolution
        if (pending != null) {
            onConsumeLocationResolution()
            runCatching { gpsSettingsLauncher.launch(pending) }
        }
    }

    // Auto-fetch live GPS when opening Emergency SOS if permission is already granted
    LaunchedEffect(Unit) {
        val fine = hasFinePerm()
        val coarse = hasCoarsePerm()
        if ((fine || coarse) && uiState.location.latitude == null && !uiState.location.isFetching) {
            onFetchGps(fine, coarse)
        }
    }

    // Automatically fill SOS location box whenever GPS resolves an address
    LaunchedEffect(uiState.location.resolvedAddress) {
        val resolved = uiState.location.resolvedAddress
        if (!resolved.isNullOrBlank() && uiState.manualSosLandmark.isBlank()) {
            onManualLandmarkChange(resolved)
        }
    }

    val sosShareMessage = SafetyRuleEngine.buildHonestSosMessage(
        liveLatitude = uiState.location.latitude,
        liveLongitude = uiState.location.longitude,
        resolvedAddress = uiState.location.resolvedAddress,
        manualLandmark = uiState.manualSosLandmark,
        isHindi = s.isHindi
    )

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                LiquidGlassCard(
                    tintOverride = if (isDark) SeverityEmergencyDarkBg else SeverityEmergencyLightBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Warning, contentDescription = null, tint = SeverityEmergencyRed)
                            Text(
                                text = s.emergencyHeading,
                                style = MaterialTheme.typography.headlineSmall,
                                color = SeverityEmergencyRed
                            )
                        }
                        if (!uiState.emergencyReasonBanner.isNullOrBlank()) {
                            Text(
                                text = uiState.emergencyReasonBanner,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        // Emergency SOS Pill Gradient Buttons (108 & 112)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .clip(RoundedCornerShape(28.dp))
                                    .background(EmergencySosGradient)
                                    .clickable { IntentHelpers.dialNumber(context, "108") }
                                    .testTag("sos_call_108_btn"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Call, contentDescription = null, tint = Color.White)
                                    Spacer(Modifier.width(6.dp))
                                    Text("108", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                            Button(
                                onClick = { IntentHelpers.dialNumber(context, "112") },
                                colors = ButtonDefaults.buttonColors(containerColor = SeverityEmergencyRed),
                                shape = RoundedCornerShape(28.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .testTag("sos_call_112_btn")
                            ) {
                                Icon(Icons.Filled.Call, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("112", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Honest GPS vs Manual Location Sharing Card
            item {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(s.shareLocationTitle, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = uiState.location.statusNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = {
                                if (hasFinePerm()) {
                                    onFetchGps(true, true)
                                } else {
                                    locationPermLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sos_get_gps_btn")
                        ) {
                            Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (uiState.location.isFetching) "Locating..." else s.useLiveGps)
                        }

                        OutlinedTextField(
                            value = uiState.manualSosLandmark,
                            onValueChange = onManualLandmarkChange,
                            label = { Text(if (s.isHindi) "आपकी GPS लोकेशन / पता" else "Your GPS Location / Landmark") },
                            singleLine = true,
                            trailingIcon = if (uiState.manualSosLandmark.isNotEmpty()) {
                                {
                                    IconButton(onClick = { onManualLandmarkChange("") }) {
                                        Icon(Icons.Filled.Close, contentDescription = "Clear location")
                                    }
                                }
                            } else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sos_manual_landmark_input")
                        )

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = sosShareMessage,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(10.dp)
                            )
                        }

                        Button(
                            onClick = {
                                IntentHelpers.sharePlainText(context, "My Doctor Emergency SOS", sosShareMessage)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("sos_share_location_btn")
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Share Honest SOS Alert")
                        }
                    }
                }
            }

            // Verified & Saved Emergency Contacts
            item {
                Text("Verified & Saved Emergency Contacts", style = MaterialTheme.typography.titleMedium)
            }
            items(uiState.emergencyContacts, key = { it.id }) { contact ->
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(contact.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${contact.phone} • ${contact.relationship}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = { IntentHelpers.sendSms(context, contact.phone, sosShareMessage) }) {
                                Icon(Icons.Filled.Sms, contentDescription = "SMS ${contact.name}", modifier = Modifier.size(16.dp))
                            }
                            Button(onClick = { IntentHelpers.dialNumber(context, contact.phone) }) {
                                Icon(Icons.Filled.Call, contentDescription = "Call ${contact.name}", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

// Screen 9: Shareable Clinical Summary Screen
@Composable
fun ClinicalSummaryScreen(
    uiState: MyDoctorUiState,
    onNavigate: (AppRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val record = uiState.selectedSummaryAssessment
    val dateStr = remember(record?.createdAt) {
        record?.let {
            SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(it.createdAt))
        } ?: ""
    }

    val shareableText = if (record != null) {
        """
        MY DOCTOR — CLINICAL TRIAGE SUMMARY
        Patient: ${uiState.prefs.displayName.ifBlank { "Family Member" }}
        Date: $dateStr
        Age Group: ${record.ageGroup}
        Symptoms: ${record.symptoms}
        Duration: ${record.durationDays} day(s)
        Severity: ${record.severityScore}/10
        Triage Level: ${record.triageSeverity}
        Red Flag Triggered: ${if (record.redFlagTriggered) "YES — Emergency Escalated" else "No"}
        Guidance: ${record.guidanceText}
        Disclaimer: Informational summary only, not a clinical diagnosis.
        """.trimIndent()
    } else ""

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text("Shareable Clinical Summary", style = MaterialTheme.typography.headlineMedium)
            }

            if (record == null) {
                item {
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("No saved symptom assessment yet.", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Complete a quick Structured Symptom Check to generate a doctor-ready summary.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Button(onClick = { onNavigate(AppRoute.ASSESSMENT) }) {
                                Text("Start Symptom Assessment")
                            }
                        }
                    }
                }
            } else {
                item {
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Triage: ${record.triageSeverity}",
                                style = MaterialTheme.typography.titleMedium,
                                color = when (record.triageSeverity) {
                                    SeverityLevel.EMERGENCY.name -> SeverityEmergencyRed
                                    SeverityLevel.MODERATE.name -> SeverityModerateAmber
                                    else -> SeverityLowGreen
                                }
                            )
                            Text("Recorded: $dateStr", style = MaterialTheme.typography.bodySmall)
                            Text("Age Group: ${record.ageGroup}", style = MaterialTheme.typography.bodyMedium)
                            Text("Symptoms: ${record.symptoms}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("Duration: ${record.durationDays} day(s) • Severity: ${record.severityScore}/10", style = MaterialTheme.typography.bodyMedium)
                            Text("Guidance: ${record.guidanceText}", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { IntentHelpers.sharePlainText(context, "My Doctor Clinical Summary", shareableText) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("summary_share_btn")
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share")
                        }
                        OutlinedButton(
                            onClick = { clipboard.setText(AnnotatedString(shareableText)) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("summary_copy_btn")
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copy")
                        }
                    }
                }
            }
        }
    }
}
