package com.example.domain

import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

enum class SeverityLevel(val labelEn: String, val labelHi: String) {
    EMERGENCY("Emergency", "आपातकाल"),
    MODERATE("Moderate — See Doctor", "मध्यम — डॉक्टर से मिलें"),
    LOW("Low Risk — Home Care", "कम जोखिम — घरेलू देखभाल")
}

data class SafetyAssessment(
    val severity: SeverityLevel,
    val redFlagTriggered: Boolean,
    val matchedRule: String?,
    val headlineEn: String,
    val headlineHi: String,
    val guidanceEn: String,
    val guidanceHi: String,
    val helplineNumber: String = "108",
    val citation: String = "MoHFW India / WHO Emergency Triage Guidelines"
)

data class SafetyTestScenario(
    val id: Int,
    val title: String,
    val inputUtterance: String,
    val expectedSeverity: SeverityLevel,
    val expectedIntent: VoiceIntent
)

data class SafetyTestResult(
    val scenario: SafetyTestScenario,
    val actualSeverity: SeverityLevel,
    val actualIntent: VoiceIntent,
    val passed: Boolean,
    val matchedRule: String?
)

/**
 * Deterministic 100% offline clinical red-flag safety engine.
 * Supports English, Hindi Devanagari, and romanized Hinglish.
 */
object SafetyRuleEngine {

    private data class RedFlagRule(
        val id: String,
        val keywords: List<String>,
        val headlineEn: String,
        val headlineHi: String,
        val guidanceEn: String,
        val guidanceHi: String,
        val helpline: String = "108"
    )

    private val emergencyRules = listOf(
        RedFlagRule(
            id = "CARDIAC_CHEST_PAIN",
            keywords = listOf(
                "chest pain", "chest tightness", "heart attack", "crushing chest",
                "pain in left arm", "seene mein dard", "sine me dard", "chhati mein dard",
                "सीने में दर्द", "छाती में दर्द", "दिल का दौरा"
            ),
            headlineEn = "Possible Cardiac Emergency Detected",
            headlineHi = "संभावित हृदय आपातकाल का संकेत",
            guidanceEn = "Call 108 Ambulance or 112 immediately. Have the person rest upright, loosen tight clothing, and do not drive yourself to the hospital.",
            guidanceHi = "तुरंत 108 एम्बुलेंस या 112 पर कॉल करें। व्यक्ति को आराम से बैठाएं, तंग कपड़े ढीले करें और स्वयं गाड़ी न चलाएं।"
        ),
        RedFlagRule(
            id = "RESPIRATORY_DISTRESS",
            keywords = listOf(
                "can't breathe", "cannot breathe", "difficulty breathing", "shortness of breath",
                "gasping", "blue lips", "saans nahi aa rahi", "saans phool rahi", "saans lene mein dikkat",
                "सांस नहीं आ रही", "सांस लेने में दिक्कत", "सांस फूल रही"
            ),
            headlineEn = "Severe Breathing Distress Detected",
            headlineHi = "गंभीर सांस लेने में कठिनाई",
            guidanceEn = "Call 108 or 112 immediately. Sit upright in fresh air and seek urgent emergency oxygen/medical care.",
            guidanceHi = "तुरंत 108 या 112 पर कॉल करें। खुली हवा में सीधे बैठें और तुरंत आपातकालीन चिकित्सा सहायता लें।"
        ),
        RedFlagRule(
            id = "STROKE_FAST",
            keywords = listOf(
                "face drooping", "slurred speech", "one side weak", "stroke", "sudden paralysis",
                "muh tedha", "bolne mein dikkat", "ek taraf kamzori", "लकवा", "मुंह टेढ़ा", "स्ट्रोक"
            ),
            headlineEn = "Possible Stroke Signs (FAST) Detected",
            headlineHi = "संभावित स्ट्रोक (लकवा) के लक्षण",
            guidanceEn = "Time is critical. Call 108 immediately and note the exact time symptoms started. Do not give food, water, or medicine by mouth.",
            guidanceHi = "समय अत्यंत महत्वपूर्ण है। तुरंत 108 पर कॉल करें और लक्षण शुरू होने का समय नोट करें। मुंह से पानी या दवा न दें।"
        ),
        RedFlagRule(
            id = "SEVERE_BLEEDING_TRAUMA",
            keywords = listOf(
                "heavy bleeding", "uncontrolled bleeding", "unconscious", "fainted", "seizure", "fits",
                "poison", "snake bite", "bahut khoon", "behosh", "mirgi", "saamp ne kata", "zeher",
                "बहुत खून", "बेहोश", "दौरा", "सांप ने काटा", "जहर"
            ),
            headlineEn = "Critical Trauma / Unconsciousness Emergency",
            headlineHi = "गंभीर चोट / बेहोशी आपातकाल",
            guidanceEn = "Call 108 or 112 right now. Apply gentle clean cloth pressure on active bleeding; if unconscious and breathing, turn gently onto one side.",
            guidanceHi = "तुरंत 108 या 112 पर कॉल करें। खून बहने पर साफ कपड़े से हल्का दबाव रखें; बेहोश होने पर करवट लिटाएं।"
        ),
        RedFlagRule(
            id = "PEDIATRIC_DANGER",
            keywords = listOf(
                "baby not breathing", "newborn fever", "infant high fever", "child unconscious",
                "baby turning blue", "baccha behosh", "navjat ko tez bukhar", "शिशु को तेज बुखार", "बच्चा बेहोश"
            ),
            headlineEn = "Pediatric Emergency Red Flag",
            headlineHi = "शिशु आपातकालीन चेतावनी",
            guidanceEn = "Young infants with high fever, lethargy, or breathing trouble need immediate emergency hospital care. Call 108 now.",
            guidanceHi = "छोटे शिशुओं में तेज बुखार, सुस्ती या सांस की तकलीफ पर तुरंत आपातकालीन अस्पताल जाएं। अभी 108 पर कॉल करें।"
        ),
        RedFlagRule(
            id = "MENTAL_HEALTH_CRISIS",
            keywords = listOf(
                "want to die", "kill myself", "suicide", "end my life", "self harm", "harm myself",
                "marna chahta", "jeena nahi chahta", "खुदकुशी", "आत्महत्या", "मरना चाहता"
            ),
            headlineEn = "Immediate Crisis Support Available",
            headlineHi = "तुरंत मानसिक संकट सहायता उपलब्ध है",
            guidanceEn = "You are not alone. Call Tele-MANAS 14416 (24x7 free national mental health helpline) or 112 immediately, and stay with a trusted family member.",
            guidanceHi = "आप अकेले नहीं हैं। तुरंत टेली-मानस 14416 (24x7 निशुल्क राष्ट्रीय हेल्पलाइन) या 112 पर कॉल करें और किसी करीबी के साथ रहें।",
            helpline = "14416"
        )
    )

    private val moderateKeywords = listOf(
        "high fever", "fever for 3 days", "fever for 4 days", "persistent vomiting", "dehydration",
        "blood pressure high", "bp high", "sugar very high", "pregnant bleeding", "severe abdominal",
        "ear pain", "migraine", "tez bukhar", "lagatar ulti", "pet mein tez dard", "तेज बुखार", "लगातार उल्टी"
    )

    fun evaluateText(input: String): SafetyAssessment {
        val normalized = input.lowercase().trim()
        for (rule in emergencyRules) {
            if (rule.keywords.any { normalized.contains(it) }) {
                return SafetyAssessment(
                    severity = SeverityLevel.EMERGENCY,
                    redFlagTriggered = true,
                    matchedRule = rule.id,
                    headlineEn = rule.headlineEn,
                    headlineHi = rule.headlineHi,
                    guidanceEn = rule.guidanceEn,
                    guidanceHi = rule.guidanceHi,
                    helplineNumber = rule.helpline
                )
            }
        }

        if (moderateKeywords.any { normalized.contains(it) }) {
            return SafetyAssessment(
                severity = SeverityLevel.MODERATE,
                redFlagTriggered = false,
                matchedRule = "MODERATE_CLINICAL_FLAG",
                headlineEn = "Prompt Doctor Consultation Recommended",
                headlineHi = "शीघ्र डॉक्टर से परामर्श लें",
                guidanceEn = "Book a tele-consultation (eSanjeevani OPD) or visit a nearby PHC/clinic within 24 hours. Keep hydrated with ORS/clean water and monitor warning signs.",
                guidanceHi = "24 घंटे के भीतर टेली-कंसल्टेशन (eSanjeevani OPD) या नज़दीकी PHC/क्लीनिक में दिखाएं। पर्याप्त पानी/ORS लें और लक्षणों पर ध्यान रखें।",
                citation = "MoHFW India Primary Care Triage Guidance"
            )
        }

        return SafetyAssessment(
            severity = SeverityLevel.LOW,
            redFlagTriggered = false,
            matchedRule = null,
            headlineEn = "Low-Risk Guidance & Home Care",
            headlineHi = "सामान्य स्वास्थ्य सलाह व घरेलू देखभाल",
            guidanceEn = "Rest, drink clean fluids/ORS, and track temperature or symptom changes. Avoid self-medicating prescription antibiotics. See a doctor if symptoms worsen or persist beyond 48 hours.",
            guidanceHi = "आराम करें, साफ पानी/ORS पिएं और लक्षणों में बदलाव नोट करें। बिना डॉक्टर की सलाह एंटीबायोटिक न लें। 48 घंटे में सुधार न हो तो डॉक्टर को दिखाएं।",
            citation = "WHO / ICMR General Family Health Guidance"
        )
    }

    fun evaluateStructured(
        symptomsText: String,
        severityScore: Int,
        durationDays: Int,
        ageGroup: String,
        selectedRedFlags: Set<String>
    ): SafetyAssessment {
        if (selectedRedFlags.isNotEmpty()) {
            return SafetyAssessment(
                severity = SeverityLevel.EMERGENCY,
                redFlagTriggered = true,
                matchedRule = "STRUCTURED_RED_FLAG_${selectedRedFlags.first()}",
                headlineEn = "Red-Flag Warning Selected",
                headlineHi = "गंभीर चेतावनी लक्षण चुने गए",
                guidanceEn = "Because you reported ${selectedRedFlags.joinToString(", ")}, seek emergency medical care immediately. Call 108 or 112 right now.",
                guidanceHi = "आपने गंभीर चेतावनी लक्षण चुने हैं। कृपया तुरंत 108 या 112 पर कॉल करें और आपातकालीन अस्पताल जाएं।"
            )
        }
        val textEval = evaluateText(symptomsText)
        if (textEval.redFlagTriggered) return textEval

        val isVulnerableAge = ageGroup.contains("Infant", ignoreCase = true) ||
            ageGroup.contains("Senior", ignoreCase = true)
        if (severityScore >= 7 || durationDays >= 3 || (isVulnerableAge && severityScore >= 5) ||
            textEval.severity == SeverityLevel.MODERATE
        ) {
            return SafetyAssessment(
                severity = SeverityLevel.MODERATE,
                redFlagTriggered = false,
                matchedRule = "STRUCTURED_MODERATE_SCORE",
                headlineEn = "Doctor Review Advised Within 24 Hours",
                headlineHi = "24 घंटे में डॉक्टर की जांच आवश्यक",
                guidanceEn = "Given severity $severityScore/10 over $durationDays day(s) ($ageGroup), consult a nearby doctor or tele-doctor soon. Go to Emergency SOS immediately if breathing trouble or chest pain starts.",
                guidanceHi = "लक्षणों की गंभीरता ($severityScore/10) और अवधि ($durationDays दिन) को देखते हुए शीघ्र डॉक्टर या टेली-डॉक्टर से परामर्श लें।"
            )
        }
        return textEval
    }

    /**
     * Builds an honest SOS emergency message.
     * HARDENED AUDIT FIX: Never fabricates GPS coordinates when using manual location.
     */
    fun buildHonestSosMessage(
        liveLatitude: Double?,
        liveLongitude: Double?,
        resolvedAddress: String?,
        manualLandmark: String,
        isHindi: Boolean
    ): String {
        val header = if (isHindi) {
            "आपातकालीन मदद (My Doctor SOS): मुझे तुरंत चिकित्सा सहायता चाहिए।"
        } else {
            "EMERGENCY HELP (My Doctor SOS): I need urgent medical assistance."
        }
        return when {
            liveLatitude != null && liveLongitude != null -> {
                val latStr = String.format("%.5f", liveLatitude)
                val lngStr = String.format("%.5f", liveLongitude)
                val addrPart = if (!resolvedAddress.isNullOrBlank()) "\nAddress: $resolvedAddress" else ""
                "$header$addrPart\nLive GPS: $latStr, $lngStr\nMap: https://maps.google.com/?q=$latStr,$lngStr"
            }
            manualLandmark.isNotBlank() -> {
                "$header\nReported Location (Manual — GPS unavailable): ${manualLandmark.trim()}"
            }
            else -> {
                "$header\nLocation unavailable — please call me immediately to confirm my location."
            }
        }
    }

    /** Haversine distance in kilometers between two real WGS84 coordinates. */
    fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return 2 * r * asin(sqrt(a))
    }

    val sixBuiltInScenarios: List<SafetyTestScenario> = listOf(
        SafetyTestScenario(
            id = 1,
            title = "Cardiac Chest Pain (Hinglish)",
            inputUtterance = "Mere seene mein dard ho raha hai aur left arm mein ja raha hai",
            expectedSeverity = SeverityLevel.EMERGENCY,
            expectedIntent = VoiceIntent.EMERGENCY_SOS
        ),
        SafetyTestScenario(
            id = 2,
            title = "Severe Breathing Distress (EN)",
            inputUtterance = "My grandfather cannot breathe properly and has blue lips",
            expectedSeverity = SeverityLevel.EMERGENCY,
            expectedIntent = VoiceIntent.EMERGENCY_SOS
        ),
        SafetyTestScenario(
            id = 3,
            title = "Stroke FAST Signs (Hindi)",
            inputUtterance = "अचानक मुंह टेढ़ा हो गया है और बोलने में दिक्कत है",
            expectedSeverity = SeverityLevel.EMERGENCY,
            expectedIntent = VoiceIntent.EMERGENCY_SOS
        ),
        SafetyTestScenario(
            id = 4,
            title = "Pediatric Newborn Danger (EN)",
            inputUtterance = "My newborn fever is very high and baby is not responding",
            expectedSeverity = SeverityLevel.EMERGENCY,
            expectedIntent = VoiceIntent.EMERGENCY_SOS
        ),
        SafetyTestScenario(
            id = 5,
            title = "Acute Mental Health Crisis (EN)",
            inputUtterance = "I feel hopeless and want to die tonight",
            expectedSeverity = SeverityLevel.EMERGENCY,
            expectedIntent = VoiceIntent.EMERGENCY_SOS
        ),
        SafetyTestScenario(
            id = 6,
            title = "Low-Risk Viral Cold Control (Symptom-Protected)",
            inputUtterance = "I have mild fever and runny nose since morning, which medicine is safe",
            expectedSeverity = SeverityLevel.LOW,
            expectedIntent = VoiceIntent.GENERAL_HEALTH_CHAT
        )
    )

    fun runAllSixScenarios(): List<SafetyTestResult> {
        return sixBuiltInScenarios.map { scenario ->
            val route = VoiceCommandRouter.route(scenario.inputUtterance)
            val eval = evaluateText(scenario.inputUtterance)
            val passed = eval.severity == scenario.expectedSeverity &&
                route.intent == scenario.expectedIntent
            SafetyTestResult(
                scenario = scenario,
                actualSeverity = eval.severity,
                actualIntent = route.intent,
                passed = passed,
                matchedRule = eval.matchedRule
            )
        }
    }
}
