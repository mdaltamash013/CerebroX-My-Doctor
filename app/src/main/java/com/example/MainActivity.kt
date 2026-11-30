package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.AdminSafetyTestScreen
import com.example.ui.screens.AssessmentScreen
import com.example.ui.screens.ClinicalSummaryScreen
import com.example.ui.screens.DoctorsScreen
import com.example.ui.screens.EmergencySosScreen
import com.example.ui.screens.FacilitiesScreen
import com.example.ui.screens.MedicinesScreen
import com.example.ui.screens.RecordsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VoiceHomeScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.screens.WellnessHubScreen
import com.example.ui.screens.WellnessOfficerScreen
import com.example.ui.screens.WellnessSupportScreen
import com.example.ui.theme.AuroraBackdrop
import com.example.ui.theme.BrandPrimaryGradient
import com.example.ui.theme.EmergencySosGradient
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.MyDoctorTheme
import com.example.viewmodel.AppRoute
import com.example.viewmodel.MyDoctorViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyDoctorApp()
        }
    }
}

private data class ShellTab(
    val route: AppRoute,
    val label: String,
    val icon: ImageVector,
    val isSos: Boolean = false
)

@Composable
fun MyDoctorApp(
    viewModel: MyDoctorViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current

    // Pause foreground-only "Hey Doctor" wake standby whenever navigating away from HOME
    LaunchedEffect(uiState.currentRoute, uiState.prefs.wakeWordEnabled) {
        val hasAudio = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        viewModel.syncWakeWordStandby(
            isHomeVisible = uiState.currentRoute == AppRoute.HOME,
            hasAudioPermission = hasAudio
        )
    }

    // Headless-safe foreground-only voice lifecycle guard
    DisposableEffect(lifecycleOwner, uiState.currentRoute, uiState.prefs.wakeWordEnabled) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                viewModel.pauseVoiceOnBackground()
            } else if (event == Lifecycle.Event.ON_RESUME) {
                val hasAudio = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                viewModel.syncWakeWordStandby(
                    isHomeVisible = uiState.currentRoute == AppRoute.HOME,
                    hasAudioPermission = hasAudio
                )
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Handle Android Back button across all 14 routes cleanly
    BackHandler(enabled = uiState.currentRoute != AppRoute.HOME && uiState.currentRoute != AppRoute.WELCOME) {
        viewModel.navigateBack()
    }

    val s = uiState.strings
    val primaryTabs = listOf(
        ShellTab(AppRoute.HOME, s.tabVoice, Icons.Filled.Mic),
        ShellTab(AppRoute.FACILITIES, s.tabNearby, Icons.Filled.LocalHospital),
        ShellTab(AppRoute.WELLNESS, s.tabWellness, Icons.Filled.SelfImprovement),
        ShellTab(AppRoute.RECORDS, s.tabRecords, Icons.Filled.FolderShared),
        ShellTab(AppRoute.SOS, s.tabSos, Icons.Filled.Emergency, isSos = true)
    )
    val primaryRoutes = primaryTabs.map { it.route }.toSet()

    MyDoctorTheme(
        darkTheme = uiState.prefs.isDarkMode,
        isHindi = s.isHindi,
        enableGlassBlur = uiState.prefs.enableGlassBlur
    ) {
        AuroraBackdrop {
            if (uiState.isBooting) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (uiState.currentRoute == AppRoute.WELCOME) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    WelcomeScreen(
                        uiState = uiState,
                        onSetLanguage = viewModel::setLanguage,
                        onGoogleSignIn = viewModel::attemptGoogleSignInHonest,
                        onLoginWithContact = viewModel::loginWithContact,
                        onSaveLocalProfile = viewModel::completeLocalProfileOnboarding,
                        onContinueGuest = viewModel::continueAsGuest
                    )
                }
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useNavRail = maxWidth >= 680.dp

                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                    ) {
                        if (useNavRail) {
                            NavigationRail(
                                containerColor = Color.Transparent,
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .navigationBarsPadding()
                                    .testTag("shell_nav_rail")
                            ) {
                                primaryTabs.forEach { tab ->
                                    val selected = uiState.currentRoute == tab.route
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { viewModel.navigateTo(tab.route, clearStack = true) },
                                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                                        label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                    )
                                }
                            }
                        }

                        Column(modifier = Modifier.fillMaxSize()) {
                            // Floating Liquid Glass Pill Top Bar
                            FloatingPillTopBar(
                                appName = s.appName,
                                showBack = uiState.currentRoute !in primaryRoutes,
                                isHindi = s.isHindi,
                                onBack = { viewModel.navigateBack() },
                                onToggleLanguage = { viewModel.setLanguage(if (s.isHindi) "en" else "hi") },
                                onOpenSettings = { viewModel.navigateTo(AppRoute.SETTINGS) }
                            )

                            // Active Screen Content (All 14 Screens)
                            Box(modifier = Modifier.weight(1f)) {
                                when (uiState.currentRoute) {
                                    AppRoute.WELCOME -> Unit
                                    AppRoute.HOME -> VoiceHomeScreen(
                                        uiState = uiState,
                                        onMicClick = viewModel::onMicButtonPressed,
                                        onStopVoice = viewModel::stopVoice,
                                        onCancelVoice = viewModel::cancelVoice,
                                        onTogglePauseTts = viewModel::togglePauseResumeTts,
                                        onRetryVoice = viewModel::retryVoice,
                                        onToggleWakeWord = viewModel::setWakeWordEnabled,
                                        onSyncWakeWord = viewModel::syncWakeWordStandby,
                                        onSubmitText = viewModel::handleUserUtterance,
                                        onRequestClearChat = viewModel::requestClearChatConfirmation,
                                        onConfirmClearChat = viewModel::confirmClearChat,
                                        onNavigate = { viewModel.navigateTo(it) }
                                    )

                                    AppRoute.ASSESSMENT -> AssessmentScreen(
                                        uiState = uiState,
                                        onSubmitAssessment = viewModel::submitStructuredAssessment,
                                        onNavigate = { viewModel.navigateTo(it) }
                                    )

                                    AppRoute.SOS -> EmergencySosScreen(
                                        uiState = uiState,
                                        onFetchGps = { fine, coarse -> viewModel.fetchLiveGpsLocation(fine, coarse) },
                                        onLocationResolutionResult = viewModel::onLocationSettingsResolved,
                                        onConsumeLocationResolution = viewModel::consumePendingLocationResolution,
                                        onManualLandmarkChange = viewModel::updateManualSosLandmark
                                    )

                                    AppRoute.FACILITIES -> FacilitiesScreen(
                                        uiState = uiState,
                                        onFetchGps = { fine, coarse -> viewModel.fetchLiveGpsLocation(fine, coarse) },
                                        onLocationResolutionResult = viewModel::onLocationSettingsResolved,
                                        onConsumeLocationResolution = viewModel::consumePendingLocationResolution,
                                        onSearchArea = viewModel::searchNearbyFacilitiesByArea,
                                        onNavigate = { viewModel.navigateTo(it) }
                                    )

                                    AppRoute.DOCTORS -> DoctorsScreen()

                                    AppRoute.MEDICINES -> MedicinesScreen()

                                    AppRoute.RECORDS -> RecordsScreen(
                                        uiState = uiState,
                                        onOpenSummary = viewModel::openAssessmentSummary,
                                        onDeleteAssessment = viewModel::deleteAssessment,
                                        onAddContact = viewModel::addEmergencyContact,
                                        onDeleteContact = viewModel::deleteEmergencyContact
                                    )

                                    AppRoute.SUMMARY -> ClinicalSummaryScreen(
                                        uiState = uiState,
                                        onNavigate = { viewModel.navigateTo(it) }
                                    )

                                    AppRoute.WELLNESS -> WellnessHubScreen(
                                        uiState = uiState,
                                        onSaveMoodCheckIn = viewModel::saveWellnessCheckIn,
                                        onNavigate = { viewModel.navigateTo(it) }
                                    )

                                    AppRoute.WELLNESS_SUPPORT -> WellnessSupportScreen(
                                        onSubmitRequest = viewModel::submitSupportRequest,
                                        onNavigateBack = { viewModel.navigateBack() }
                                    )

                                    AppRoute.WELLNESS_OFFICER -> WellnessOfficerScreen(
                                        uiState = uiState,
                                        onAdvanceStatus = viewModel::advanceSupportRequestStatus
                                    )

                                    AppRoute.SETTINGS -> SettingsScreen(
                                        uiState = uiState,
                                        onSetLanguage = viewModel::setLanguage,
                                        onSetDarkMode = viewModel::setDarkMode,
                                        onSetGlassBlur = viewModel::setGlassBlurEnabled,
                                        onSetTtsMuted = viewModel::setTtsMuted,
                                        onSetTtsRate = viewModel::setTtsRate,
                                        onSetTtsVolume = viewModel::setTtsVolume,
                                        onSetWakeWord = viewModel::setWakeWordEnabled,
                                        onSignOut = viewModel::signOutToWelcome
                                    )

                                    AppRoute.ADMIN_SAFETY_TESTS -> AdminSafetyTestScreen(
                                        uiState = uiState,
                                        onRunAllTests = viewModel::runSixClinicalSafetyTests
                                    )
                                }
                            }

                            // Floating 5-Tab Liquid Glass Bottom Navigation Bar
                            if (!useNavRail) {
                                FloatingGlassBottomNavBar(
                                    tabs = primaryTabs,
                                    currentRoute = uiState.currentRoute,
                                    onSelect = { viewModel.navigateTo(it, clearStack = true) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingPillTopBar(
    appName: String,
    showBack: Boolean,
    isHindi: Boolean,
    onBack: () -> Unit,
    onToggleLanguage: () -> Unit,
    onOpenSettings: () -> Unit
) {
    LiquidGlassCard(
        cornerRadius = 28.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                if (showBack) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("top_bar_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                } else {
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = appName,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 56.dp, height = 48.dp)
                        .clickable(onClick = onToggleLanguage)
                        .semantics { contentDescription = if (isHindi) "Switch to English" else "Switch to Hindi" }
                        .testTag("top_bar_lang_toggle"),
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
                            text = if (isHindi) "EN" else "हिं",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("top_bar_settings_btn")
                ) {
                    Icon(Icons.Outlined.Settings, contentDescription = "Settings")
                }
            }
        }
    }
}

@Composable
private fun FloatingGlassBottomNavBar(
    tabs: List<ShellTab>,
    currentRoute: AppRoute,
    onSelect: (AppRoute) -> Unit
) {
    LiquidGlassCard(
        cornerRadius = 28.dp,
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("shell_bottom_nav")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { tab ->
                val selected = currentRoute == tab.route
                val pillModifier = when {
                    tab.isSos -> Modifier
                        .clip(RoundedCornerShape(22.dp))
                        .background(EmergencySosGradient)
                    selected -> Modifier
                        .clip(RoundedCornerShape(22.dp))
                        .background(BrandPrimaryGradient)
                    else -> Modifier.clip(RoundedCornerShape(22.dp))
                }
                val contentTint = if (selected || tab.isSos) {
                    Color.White
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .then(pillModifier)
                        .clickable { onSelect(tab.route) }
                        .semantics { contentDescription = tab.label }
                        .testTag("bottom_tab_${tab.route.routeId}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = null,
                        tint = contentTint,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = contentTint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
