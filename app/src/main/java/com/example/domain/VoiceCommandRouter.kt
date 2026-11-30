package com.example.domain

enum class VoiceIntent {
    EMERGENCY_SOS,
    SYMPTOM_ASSESSMENT,
    NEARBY_FACILITIES,
    TELE_DOCTORS,
    MEDICINE_GUIDE,
    HEALTH_RECORDS,
    CLINICAL_SUMMARY,
    MENTAL_WELLNESS,
    SETTINGS,
    GENERAL_HEALTH_CHAT
}

data class RoutedVoiceCommand(
    val intent: VoiceIntent,
    val safetyAssessment: SafetyAssessment,
    val extractedQuery: String,
    val routeReason: String
)

/**
 * Deterministic 10-intent Voice Command Router with strict Symptom-Protection Precedence:
 * 1. Offline Red-Flag Override -> ALWAYS escalates to EMERGENCY_SOS.
 * 2. Explicit Symptom Assessment trigger -> SYMPTOM_ASSESSMENT.
 * 3. Symptom-Protection Guard -> Active symptom utterances stay in clinical triage/chat
 *    instead of being misrouted to passive directory screens.
 */
object VoiceCommandRouter {

    private val explicitSosTriggers = listOf(
        "open sos", "call ambulance", "call 108", "call 112", "emergency sos",
        "ambulance bulao", "emergency help", "आपातकाल", "एम्बुलेंस बुलाओ"
    )

    private val explicitAssessmentTriggers = listOf(
        "start symptom", "symptom assessment", "symptom check", "check my symptoms",
        "lakshan jaanch", "lakshan check", "लक्षण जांच"
    )

    private val activeSymptomIndicators = listOf(
        "i have", "feeling", "pain", "fever", "bukhar", "dard", "cough", "khansi",
        "cold", "headache", "vomit", "ulti", "diarrhea", "dast", "rash", "dizzy",
        "chakkar", "sore throat", "nausea", "weakness", "acidity", "gas", "bukhaar",
        "बुखार", "दर्द", "खांसी", "उल्टी", "चक्कर", "जुकाम"
    )

    fun route(rawUtterance: String): RoutedVoiceCommand {
        val text = rawUtterance.trim()
        val lower = text.lowercase()

        // Tier 1: Deterministic Offline Red-Flag Override (HIGHEST PRECEDENCE)
        val safety = SafetyRuleEngine.evaluateText(text)
        if (safety.redFlagTriggered || explicitSosTriggers.any { lower.contains(it) }) {
            return RoutedVoiceCommand(
                intent = VoiceIntent.EMERGENCY_SOS,
                safetyAssessment = safety,
                extractedQuery = text,
                routeReason = if (safety.redFlagTriggered) {
                    "Offline red-flag override (${safety.matchedRule})"
                } else {
                    "Explicit SOS command"
                }
            )
        }

        // Tier 2: Explicit Symptom Assessment Command Routing
        if (explicitAssessmentTriggers.any { lower.contains(it) }) {
            return RoutedVoiceCommand(
                intent = VoiceIntent.SYMPTOM_ASSESSMENT,
                safetyAssessment = safety,
                extractedQuery = text,
                routeReason = "Explicit symptom assessment command"
            )
        }

        // Tier 3: Symptom-Protection Precedence Guard
        val hasActiveSymptomComplaint = activeSymptomIndicators.any { lower.contains(it) }
        if (hasActiveSymptomComplaint) {
            return RoutedVoiceCommand(
                intent = VoiceIntent.GENERAL_HEALTH_CHAT,
                safetyAssessment = safety,
                extractedQuery = text,
                routeReason = "Symptom-protection precedence kept utterance in clinical guidance"
            )
        }

        // Tier 4: Explicit Navigation Intents (remaining 7 of 10 intents)
        return when {
            containsAny(lower, listOf("clinical summary", "doctor report", "share summary", "रिपोर्ट")) ->
                RoutedVoiceCommand(VoiceIntent.CLINICAL_SUMMARY, safety, text, "Clinical summary intent")

            containsAny(lower, listOf("nearby", "hospital", "clinic", "phc", "pharmacy", "nearest", "अस्पताल", "नजदीकी")) ->
                RoutedVoiceCommand(VoiceIntent.NEARBY_FACILITIES, safety, text, "Nearby facilities intent")

            containsAny(lower, listOf("tele doctor", "talk to doctor", "online doctor", "esanjeevani", "consult doctor", "डॉक्टर से बात")) ->
                RoutedVoiceCommand(VoiceIntent.TELE_DOCTORS, safety, text, "Tele-doctor directory intent")

            containsAny(lower, listOf("medicine", "tablet", "paracetamol", "ors", "dawai", "dawa", "दवा")) ->
                RoutedVoiceCommand(VoiceIntent.MEDICINE_GUIDE, safety, text, "Medicine safety guide intent")

            containsAny(lower, listOf("record", "history", "emergency contact", "saved contact", "रिकॉर्ड")) ->
                RoutedVoiceCommand(VoiceIntent.HEALTH_RECORDS, safety, text, "Health records intent")

            containsAny(lower, listOf("wellness", "mental", "stress", "anxiety", "breathing", "tele-manas", "मानसिक", "तनाव")) ->
                RoutedVoiceCommand(VoiceIntent.MENTAL_WELLNESS, safety, text, "Mental wellness intent")

            containsAny(lower, listOf("setting", "language", "voice speed", "dark mode", "blur", "सेटिंग्स", "भाषा")) ->
                RoutedVoiceCommand(VoiceIntent.SETTINGS, safety, text, "Settings intent")

            else ->
                RoutedVoiceCommand(VoiceIntent.GENERAL_HEALTH_CHAT, safety, text, "General bilingual health chat")
        }
    }

    private fun containsAny(text: String, keywords: List<String>): Boolean =
        keywords.any { text.contains(it) }
}
