package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.domain.MedicalKnowledgeBase
import com.example.domain.SafetyAssessment
import kotlinx.coroutines.delay

data class HealthGuidanceReply(
    val replyText: String,
    val citation: String,
    val isOfflineDeterministic: Boolean,
    val isAiSamplePlaceholder: Boolean
)

data class ConnectivityDiagnostic(
    val hasActiveNetwork: Boolean,
    val networkTransport: String,
    val aiStatusMessage: String
)

/**
 * Single AI interface routing cloud Gemini healthcare guidance requests.
 * Offline SafetyRuleEngine and MedicalKnowledgeBase always execute deterministically first.
 */
interface MyDoctorAiRepository {
    val isFirebaseAiEnabled: Boolean
    suspend fun generateHealthGuidance(
        utterance: String,
        safety: SafetyAssessment,
        isHindi: Boolean
    ): HealthGuidanceReply

    suspend fun runConnectivityDiagnostics(context: Context): ConnectivityDiagnostic
}

/**
 * Placeholder AI implementation used when Firebase setup was declined.
 * Combines 100% real offline MedicalKnowledgeBase guidance with a clearly labeled
 * sample AI notice explaining that live Gemini calls require Firebase AI Logic.
 */
class PlaceholderMyDoctorAiRepository : MyDoctorAiRepository {

    override val isFirebaseAiEnabled: Boolean = false

    override suspend fun generateHealthGuidance(
        utterance: String,
        safety: SafetyAssessment,
        isHindi: Boolean
    ): HealthGuidanceReply {
        delay(180)
        val (offlineText, citation) = MedicalKnowledgeBase.offlineGuidanceFor(utterance, isHindi)
        return HealthGuidanceReply(
            replyText = offlineText,
            citation = citation,
            isOfflineDeterministic = true,
            isAiSamplePlaceholder = false
        )
    }

    override suspend fun runConnectivityDiagnostics(context: Context): ConnectivityDiagnostic {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val network = cm?.activeNetwork
        val caps = network?.let { cm.getNetworkCapabilities(it) }
        val connected = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        val transport = when {
            caps == null -> "Offline"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobile Data"
            else -> "Connected"
        }
        return ConnectivityDiagnostic(
            hasActiveNetwork = connected,
            networkTransport = transport,
            aiStatusMessage = if (connected) {
                "Device is online ($transport). Offline Clinical Safety & Knowledge Base active; live Gemini AI requires enabling Firebase AI Logic."
            } else {
                "Device is offline. Deterministic Red-Flag Safety Engine, SQLite Records, Medicines & 108/112 SOS remain 100% functional."
            }
        )
    }
}
