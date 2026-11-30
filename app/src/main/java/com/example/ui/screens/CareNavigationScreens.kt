package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.EmergencyContactEntity
import com.example.data.local.SymptomAssessmentEntity
import com.example.domain.MedicalKnowledgeBase
import com.example.domain.SafetyRuleEngine
import com.example.ui.IntentHelpers
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.SeverityEmergencyLightBg
import com.example.ui.theme.SeverityEmergencyRed
import com.example.ui.theme.SeverityLowGreen
import com.example.ui.theme.SeverityLowLightBg
import com.example.ui.theme.SeverityModerateAmber
import com.example.viewmodel.AppRoute
import com.example.viewmodel.MyDoctorUiState
import java.util.Locale

// Screen 5: Nearby Facilities Directory (High-Accuracy GPS + Google Places API + Area Search)
@Composable
fun FacilitiesScreen(
    uiState: MyDoctorUiState,
    onFetchGps: (Boolean, Boolean) -> Unit,
    onLocationResolutionResult: (Boolean, Boolean, Boolean) -> Unit,
    onConsumeLocationResolution: () -> Unit,
    onSearchArea: (String) -> Unit,
    onNavigate: (AppRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var cityQuery by remember { mutableStateOf(uiState.location.resolvedAddress.orEmpty()) }
    var selectedCategory by remember { mutableStateOf("All") }

    // Auto-fill search bar whenever GPS resolves the user's real location
    LaunchedEffect(uiState.location.resolvedAddress) {
        val resolved = uiState.location.resolvedAddress
        if (!resolved.isNullOrBlank()) {
            cityQuery = resolved
        }
    }

    val hasFinePerm = {
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    }
    val hasCoarsePerm = {
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val fine = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarse = perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        onFetchGps(fine, coarse)
    }

    // Native Android "Turn on High-Accuracy Location" system dialog launcher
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

    // Auto-fetch high-accuracy GPS & nearby clinics/hospitals when opening Nearby tab
    LaunchedEffect(Unit) {
        val fine = hasFinePerm()
        val coarse = hasCoarsePerm()
        if ((fine || coarse) && uiState.location.latitude == null && !uiState.location.isFetching) {
            onFetchGps(fine, coarse)
        }
    }

    val lat = uiState.location.latitude
    val lng = uiState.location.longitude

    // Strictly show ONLY real live facilities within 10 km of user's GPS/searched location (no hardcoded suggested list!)
    val filtered = remember(selectedCategory, lat, lng, uiState.liveNearbyFacilities) {
        val withinTenKm = if (lat != null && lng != null) {
            uiState.liveNearbyFacilities.filter {
                SafetyRuleEngine.haversineKm(lat, lng, it.latitude, it.longitude) <= 10.0
            }
        } else {
            uiState.liveNearbyFacilities
        }

        val byCategory = withinTenKm.filter { f ->
            when (selectedCategory) {
                "Hospital" -> f.type.contains("hospital", ignoreCase = true) || f.type.contains("phc", ignoreCase = true)
                "Clinic" -> f.type.contains("clinic", ignoreCase = true) || f.type.contains("doctor", ignoreCase = true)
                "Pharmacy" -> f.type.contains("pharmacy", ignoreCase = true) || f.type.contains("aushadhi", ignoreCase = true)
                else -> true
            }
        }

        if (lat != null && lng != null) {
            byCategory.sortedBy { SafetyRuleEngine.haversineKm(lat, lng, it.latitude, it.longitude) }
        } else {
            byCategory
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Nearby Clinics & Hospitals", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
                    TextButton(onClick = { onNavigate(AppRoute.DOCTORS) }) {
                        Text("Tele-Doctors")
                    }
                }
            }

            item {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = cityQuery,
                                onValueChange = { cityQuery = it },
                                label = { Text("Your GPS location / search area") },
                                singleLine = true,
                                trailingIcon = if (cityQuery.isNotEmpty()) {
                                    {
                                        IconButton(onClick = { cityQuery = "" }) {
                                            Icon(Icons.Filled.Close, contentDescription = "Clear location")
                                        }
                                    }
                                } else null,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("facilities_search_input")
                            )
                            Button(
                                onClick = { onSearchArea(cityQuery) },
                                enabled = cityQuery.trim().length >= 2 && !uiState.isFetchingNearbyFacilities,
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("facilities_area_search_btn")
                            ) {
                                Icon(Icons.Filled.Search, contentDescription = "Search area", modifier = Modifier.size(18.dp))
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = uiState.location.statusNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (lat != null) SeverityLowGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (lat != null) FontWeight.SemiBold else FontWeight.Normal
                                )
                                if (!uiState.nearbyFacilitiesStatus.isNullOrBlank()) {
                                    Text(
                                        text = uiState.nearbyFacilitiesStatus,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    val fine = hasFinePerm()
                                    val coarse = hasCoarsePerm()
                                    if (fine) {
                                        onFetchGps(true, true)
                                    } else {
                                        // Always request BOTH Fine (High-Accuracy) & Coarse permissions together
                                        permLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    }
                                },
                                enabled = !uiState.location.isFetching,
                                modifier = Modifier.testTag("facilities_gps_btn")
                            ) {
                                if (uiState.location.isFetching) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                Spacer(Modifier.width(4.dp))
                                Text("My GPS")
                            }
                        }

                        // Prompt to upgrade from Approximate to Precise High-Accuracy GPS if user only granted coarse
                        if (uiState.location.needsPrecisePermissionUpgrade) {
                            OutlinedButton(
                                onClick = {
                                    permLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("facilities_upgrade_precise_gps_btn")
                            ) {
                                Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Enable High-Accuracy (Precise) GPS")
                            }
                        }

                        // Category Filter Chips
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("All", "Hospital", "Clinic", "Pharmacy").forEach { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat },
                                    label = { Text(cat) }
                                )
                            }
                        }

                        // Direct Google Maps shortcut around user's real location
                        OutlinedButton(
                            onClick = {
                                val query = when {
                                    lat != null && lng != null -> "hospitals and clinics near ${String.format(Locale.US, "%.5f,%.5f", lat, lng)}"
                                    cityQuery.isNotBlank() -> "hospitals and clinics near $cityQuery"
                                    else -> "hospitals and clinics near me"
                                }
                                IntentHelpers.openMapQuery(context, query)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("facilities_open_maps_btn")
                        ) {
                            Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Open All Nearby Hospitals in Google Maps")
                        }
                    }
                }
            }

            if (uiState.isFetchingNearbyFacilities) {
                item {
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                            Text(
                                text = "Finding all hospitals & clinics within 10 km...",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }

            if (filtered.isEmpty() && !uiState.isFetchingNearbyFacilities) {
                item {
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (lat != null && lng != null) {
                                    "No $selectedCategory listings found within 10 km right now."
                                } else {
                                    "Tap 'My GPS' or enter your city/area above to see all hospitals & clinics within 10 km."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (lat != null && lng != null) {
                                Button(
                                    onClick = { onFetchGps(hasFinePerm(), hasCoarsePerm()) },
                                    modifier = Modifier.testTag("facilities_retry_nearby_btn")
                                ) {
                                    Text("Retry 10 km Search")
                                }
                            }
                        }
                    }
                }
            }

            items(filtered, key = { it.id }) { fac ->
                val distKm = if (lat != null && lng != null) {
                    SafetyRuleEngine.haversineKm(lat, lng, fac.latitude, fac.longitude)
                } else null
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(fac.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            if (distKm != null) {
                                Text(
                                    text = String.format(Locale.US, "%.1f km", distKm),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${fac.type} • ${fac.city}${if (fac.open24x7) " • 24×7" else ""}",
                                style = MaterialTheme.typography.bodySmall,
                                color = SeverityLowGreen
                            )
                            if (fac.isOpenNow != null) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (fac.isOpenNow) SeverityLowLightBg else SeverityEmergencyLightBg
                                ) {
                                    Text(
                                        text = if (fac.isOpenNow) "Open Now" else "Closed",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (fac.isOpenNow) SeverityLowGreen else SeverityEmergencyRed,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        if (fac.rating != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Star,
                                    contentDescription = "Rating",
                                    tint = SeverityModerateAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (fac.userRatingCount != null) {
                                        String.format(Locale.US, "%.1f (%d reviews)", fac.rating, fac.userRatingCount)
                                    } else {
                                        String.format(Locale.US, "%.1f", fac.rating)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                        Text(fac.address, style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = if (fac.phone.isNotBlank()) {
                                "Phone: ${fac.phone}"
                            } else {
                                "Phone: Unavailable"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = if (fac.phone.isNotBlank()) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (fac.phone.isNotBlank()) {
                                Button(onClick = { IntentHelpers.dialNumber(context, fac.phone) }) {
                                    Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Call")
                                }
                            } else {
                                OutlinedButton(
                                    onClick = {},
                                    enabled = false
                                ) {
                                    Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Unavailable")
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    val dest = "${fac.latitude},${fac.longitude} (${fac.name})"
                                    IntentHelpers.openMapQuery(context, dest)
                                }
                            ) {
                                Icon(Icons.Filled.Directions, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Directions")
                            }
                        }
                    }
                }
            }
        }
    }
}

// Screen 6: Tele-Doctor Directory Screen
@Composable
fun DoctorsScreen(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    val docs = remember(query) {
        MedicalKnowledgeBase.teleDoctors.filter {
            query.isBlank() ||
                it.name.contains(query, ignoreCase = true) ||
                it.specialty.contains(query, ignoreCase = true) ||
                it.languages.contains(query, ignoreCase = true)
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { Text("Tele-Doctor Directory", style = MaterialTheme.typography.headlineMedium) }
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Filter by specialty or language") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            items(docs, key = { it.id }) { doc ->
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(doc.name, style = MaterialTheme.typography.titleMedium)
                        Text("${doc.specialty} • ${doc.feeLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        Text("Languages: ${doc.languages}", style = MaterialTheme.typography.bodySmall)
                        Text("Hours: ${doc.availability}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { IntentHelpers.openWebUrl(context, doc.consultUrl) }) {
                                Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Consult Portal")
                            }
                            OutlinedButton(onClick = { IntentHelpers.dialNumber(context, doc.phone) }) {
                                Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Call ${doc.phone}")
                            }
                        }
                    }
                }
            }
        }
    }
}

// Screen 7: OTC / Rx Medicine Safety Guide Screen
@Composable
fun MedicinesScreen(
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var filterRx by remember { mutableStateOf<Boolean?>(null) }

    val meds = remember(query, filterRx) {
        MedicalKnowledgeBase.medicines.filter { m ->
            (filterRx == null || m.isRxOnly == filterRx) &&
                (query.isBlank() || m.name.contains(query, ignoreCase = true) || m.commonUse.contains(query, ignoreCase = true))
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { Text("OTC / Rx Medicine Safety Guide", style = MaterialTheme.typography.headlineMedium) }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text("Search Paracetamol, ORS, Antibiotics...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = filterRx == null, onClick = { filterRx = null }, label = { Text("All") })
                        FilterChip(selected = filterRx == false, onClick = { filterRx = false }, label = { Text("OTC") })
                        FilterChip(selected = filterRx == true, onClick = { filterRx = true }, label = { Text("Rx Caution") })
                    }
                }
            }
            items(meds, key = { it.id }) { med ->
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(med.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (med.isRxOnly) SeverityEmergencyLightBg else SeverityLowLightBg
                            ) {
                                Text(
                                    text = med.category,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (med.isRxOnly) SeverityEmergencyRed else SeverityLowGreen,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Text("Use: ${med.commonUse}", style = MaterialTheme.typography.bodyMedium)
                        Text("Safety: ${med.safetyNote}", style = MaterialTheme.typography.bodySmall, color = SeverityModerateAmber)
                        Text("Contraindications: ${med.contraindications}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

// Screen 8: Personal Health Records & Emergency Contacts CRUD (SQLite)
@Composable
fun RecordsScreen(
    uiState: MyDoctorUiState,
    onOpenSummary: (SymptomAssessmentEntity) -> Unit,
    onDeleteAssessment: (Long) -> Unit,
    onAddContact: (String, String, String) -> String?,
    onDeleteContact: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSegment by remember { mutableIntStateOf(0) }
    var newName by remember { mutableStateOf("") }
    var newPhone by remember { mutableStateOf("") }
    var newRelation by remember { mutableStateOf("Family") }
    var contactError by remember { mutableStateOf<String?>(null) }
    var pendingDeleteAssessment by remember { mutableStateOf<SymptomAssessmentEntity?>(null) }
    var pendingDeleteContact by remember { mutableStateOf<EmergencyContactEntity?>(null) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { Text("Health Records & Contacts", style = MaterialTheme.typography.headlineMedium) }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedSegment == 0,
                        onClick = { selectedSegment = 0 },
                        label = { Text("Assessments (${uiState.assessments.size})") },
                        modifier = Modifier.testTag("records_tab_assessments")
                    )
                    FilterChip(
                        selected = selectedSegment == 1,
                        onClick = { selectedSegment = 1 },
                        label = { Text("Emergency Contacts (${uiState.emergencyContacts.size})") },
                        modifier = Modifier.testTag("records_tab_contacts")
                    )
                }
            }

            if (selectedSegment == 0) {
                if (uiState.assessments.isEmpty()) {
                    item {
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "No symptom assessments saved yet. Complete a Symptom Check to store records locally in SQLite.",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(uiState.assessments, key = { it.id }) { item ->
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(item.symptoms, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                    IconButton(onClick = { pendingDeleteAssessment = item }) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete record", tint = SeverityEmergencyRed)
                                    }
                                }
                                Text("Triage: ${item.triageSeverity} • Severity ${item.severityScore}/10 • ${item.durationDays}d", style = MaterialTheme.typography.bodySmall)
                                OutlinedButton(onClick = { onOpenSummary(item) }) {
                                    Text("Open Shareable Summary")
                                }
                            }
                        }
                    }
                }
            } else {
                // Add Emergency Contact Form
                item {
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Add Personal Emergency Contact", style = MaterialTheme.typography.titleSmall)
                            OutlinedTextField(
                                value = newName,
                                onValueChange = { newName = it; contactError = null },
                                label = { Text("Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("contact_name_input")
                            )
                            OutlinedTextField(
                                value = newPhone,
                                onValueChange = { newPhone = it; contactError = null },
                                label = { Text("Phone Number") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("contact_phone_input")
                            )
                            OutlinedTextField(
                                value = newRelation,
                                onValueChange = { newRelation = it },
                                label = { Text("Relationship (e.g. Son, Doctor)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (contactError != null) {
                                Text(contactError!!, color = SeverityEmergencyRed, style = MaterialTheme.typography.bodySmall)
                            }
                            Button(
                                onClick = {
                                    val err = onAddContact(newName, newPhone, newRelation)
                                    contactError = err
                                    if (err == null) {
                                        newName = ""
                                        newPhone = ""
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().testTag("contact_add_btn")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Save Contact")
                            }
                        }
                    }
                }

                items(uiState.emergencyContacts, key = { it.id }) { contact ->
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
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
                            if (!contact.isVerifiedDefault) {
                                IconButton(
                                    onClick = { pendingDeleteContact = contact },
                                    modifier = Modifier.testTag("delete_contact_${contact.id}")
                                ) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete ${contact.name}", tint = SeverityEmergencyRed)
                                }
                            } else {
                                Text("Verified", style = MaterialTheme.typography.labelSmall, color = SeverityLowGreen)
                            }
                        }
                    }
                }
            }
        }
    }

    // Explicit destructive delete confirmation dialogs
    if (pendingDeleteAssessment != null) {
        val target = pendingDeleteAssessment!!
        AlertDialog(
            onDismissRequest = { pendingDeleteAssessment = null },
            title = { Text("Delete Health Record?") },
            text = { Text("Permanently remove \"${target.symptoms}\" from local SQLite storage?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteAssessment(target.id)
                        pendingDeleteAssessment = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SeverityEmergencyRed)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteAssessment = null }) { Text("Cancel") }
            }
        )
    }

    if (pendingDeleteContact != null) {
        val target = pendingDeleteContact!!
        AlertDialog(
            onDismissRequest = { pendingDeleteContact = null },
            title = { Text("Delete Emergency Contact?") },
            text = { Text("Remove ${target.name} (${target.phone}) from your emergency contacts?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteContact(target.id)
                        pendingDeleteContact = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SeverityEmergencyRed)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteContact = null }) { Text("Cancel") }
            }
        )
    }
}
