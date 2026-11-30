package com.example.domain

data class HealthFacility(
    val id: String,
    val name: String,
    val type: String,
    val city: String,
    val address: String,
    val phone: String,
    val latitude: Double,
    val longitude: Double,
    val open24x7: Boolean,
    val rating: Double? = null,
    val userRatingCount: Int? = null,
    val isOpenNow: Boolean? = null,
    val sourceLabel: String = "Offline"
)

data class TeleDoctor(
    val id: String,
    val name: String,
    val specialty: String,
    val languages: String,
    val availability: String,
    val feeLabel: String,
    val phone: String,
    val consultUrl: String
)

data class MedicineSafetyItem(
    val id: String,
    val name: String,
    val genericName: String,
    val category: String, // "OTC" or "Rx Only"
    val commonUse: String,
    val safetyNote: String,
    val contraindications: String,
    val isRxOnly: Boolean
)

/**
 * Curated 100% offline Indian primary-care medical knowledge base,
 * healthcare facilities directory, tele-doctor directory, and OTC/Rx medicine safety guide.
 */
object MedicalKnowledgeBase {

    fun offlineGuidanceFor(query: String, isHindi: Boolean): Pair<String, String> {
        val q = query.lowercase()
        return when {
            q.contains("fever") || q.contains("bukhar") || q.contains("बुखार") -> {
                if (isHindi) {
                    "हल्के बुखार में आराम करें, गुनगुने पानी से स्पंजिंग करें और पर्याप्त पानी या ORS पिएं। यदि बुखार 102°F से ऊपर हो, 3 दिन से अधिक रहे, या बच्चे/बुजुर्ग को सुस्ती हो, तो डॉक्टर को दिखाएं।" to
                        "स्रोत: MoHFW India / WHO Fever Home-Care Guidance"
                } else {
                    "For mild fever, rest, use tepid water sponging, and drink plenty of clean water or ORS. Consult a doctor if fever exceeds 102°F, lasts beyond 3 days, or accompanies stiff neck, rash, or drowsiness." to
                        "Citation: MoHFW India / WHO Primary Care Guidance"
                }
            }
            q.contains("cough") || q.contains("cold") || q.contains("khansi") || q.contains("खांसी") -> {
                if (isHindi) {
                    "सामान्य सर्दी-खांसी में गुनगुना पानी, भाप (steam) और आराम मददगार होते हैं। 1 साल से कम के बच्चे को शहद न दें और बिना डॉक्टर की सलाह एंटीबायोटिक न लें। सांस फूलने पर तुरंत 108 पर कॉल करें।" to
                        "स्रोत: ICMR / WHO Respiratory Care Guidance"
                } else {
                    "For mild viral cough or cold, warm fluids, steam inhalation, and rest help recovery. Do not give honey to infants under 1 year, and never self-medicate prescription antibiotics. Seek urgent care if breathing becomes difficult." to
                        "Citation: ICMR / WHO Respiratory Care Guidance"
                }
            }
            q.contains("diarrhea") || q.contains("vomit") || q.contains("dast") || q.contains("ulti") || q.contains("उल्टी") -> {
                if (isHindi) {
                    "दस्त या उल्टी में सबसे ज़रूरी WHO-ORS का घोल छोटे-छोटे घूंट में पीना है। यदि पेशाब बहुत कम हो, चक्कर आएं या खून आए, तो तुरंत नज़दीकी PHC/अस्पताल जाएं।" to
                        "स्रोत: WHO / MoHFW Oral Rehydration Guidelines"
                } else {
                    "Prevent dehydration first with small frequent sips of WHO-formula ORS. Seek prompt medical care if unable to keep fluids down, urine output drops sharply, or blood appears in stool." to
                        "Citation: WHO / MoHFW Oral Rehydration Guidelines"
                }
            }
            q.contains("headache") || q.contains("sir dard") || q.contains("सिर दर्द") -> {
                if (isHindi) {
                    "सामान्य सिरदर्द में शांत कमरे में आराम करें, पानी पिएं और स्क्रीन से दूरी रखें। यदि अचानक बेहद तेज़ सिरदर्द, धुंधला दिखना या गर्दन में अकड़न हो, तो तुरंत आपातकालीन जांच कराएं।" to
                        "स्रोत: WHO Primary Care Headache Guidance"
                } else {
                    "Rest in a quiet, dim room, hydrate well, and check for eye strain or skipped meals. Sudden thunderclap headache, vision loss, confusion, or stiff neck requires immediate emergency evaluation." to
                        "Citation: WHO Primary Care Headache Guidance"
                }
            }
            else -> {
                if (isHindi) {
                    "आपका सवाल नोट किया गया है। आराम, साफ पानी और लक्षणों की निगरानी रखें। बेहतर जांच के लिए 'लक्षण जांच' शुरू करें या eSanjeevani टेली-डॉक्टर से बात करें। गंभीर लक्षण दिखने पर 108/112 पर कॉल करें।" to
                        "स्रोत: MoHFW India Citizen Health Guidance"
                } else {
                    "Thank you for sharing your concern. Rest, stay hydrated, and monitor for any new warning signs. You can run a Structured Symptom Check for a shareable doctor summary or connect with a Tele-Doctor. Call 108/112 if any emergency symptoms develop." to
                        "Citation: MoHFW India Citizen Health Guidance"
                }
            }
        }
    }

    val facilities: List<HealthFacility> = listOf(
        HealthFacility(
            id = "fac_aiims_del",
            name = "AIIMS Emergency & Trauma Center",
            type = "Tertiary Govt Hospital",
            city = "New Delhi",
            address = "Sri Aurobindo Marg, Ansari Nagar, New Delhi",
            phone = "01126588500",
            latitude = 28.5672,
            longitude = 77.2100,
            open24x7 = true
        ),
        HealthFacility(
            id = "fac_phc_lucknow",
            name = "Community Health Center (CHC) Alambagh",
            type = "CHC / Public Clinic",
            city = "Lucknow",
            address = "Kanpur Road, Alambagh, Lucknow, UP",
            phone = "104",
            latitude = 26.8124,
            longitude = 80.9036,
            open24x7 = true
        ),
        HealthFacility(
            id = "fac_jan_aushadhi_jaipur",
            name = "Pradhan Mantri Jan Aushadhi Kendra",
            type = "Generic Pharmacy",
            city = "Jaipur",
            address = "SMS Hospital Road, Ashok Nagar, Jaipur",
            phone = "18001808080",
            latitude = 26.9061,
            longitude = 75.8169,
            open24x7 = false
        ),
        HealthFacility(
            id = "fac_district_patna",
            name = "PMCH District Emergency Hospital",
            type = "District Hospital",
            city = "Patna",
            address = "Ashok Rajpath, Patna, Bihar",
            phone = "108",
            latitude = 25.6207,
            longitude = 85.1585,
            open24x7 = true
        ),
        HealthFacility(
            id = "fac_kem_mumbai",
            name = "KEM Municipal General Hospital",
            type = "Public General Hospital",
            city = "Mumbai",
            address = "Acharya Donde Marg, Parel, Mumbai",
            phone = "02224107000",
            latitude = 19.0022,
            longitude = 72.8414,
            open24x7 = true
        ),
        HealthFacility(
            id = "fac_nimhans_blr",
            name = "NIMHANS & General Emergency Hub",
            type = "Public Specialty Hospital",
            city = "Bengaluru",
            address = "Hosur Road, Lakkasandra, Bengaluru",
            phone = "08026995000",
            latitude = 12.9432,
            longitude = 77.5969,
            open24x7 = true
        )
    )

    val teleDoctors: List<TeleDoctor> = listOf(
        TeleDoctor(
            id = "doc_esanjeevani",
            name = "eSanjeevani National OPD (MoHFW)",
            specialty = "General Medicine & Family Care",
            languages = "Hindi, English, Regional",
            availability = "Mon–Sat • 8:00 AM – 8:00 PM",
            feeLabel = "Free Govt Service",
            phone = "104",
            consultUrl = "https://esanjeevani.mohfw.gov.in/"
        ),
        TeleDoctor(
            id = "doc_meera",
            name = "Dr. Meera Sharma, MBBS MD",
            specialty = "General Medicine",
            languages = "Hindi, English",
            availability = "Daily • 9:00 AM – 9:00 PM",
            feeLabel = "Tele-OPD Directory",
            phone = "104",
            consultUrl = "https://esanjeevani.mohfw.gov.in/"
        ),
        TeleDoctor(
            id = "doc_rajesh",
            name = "Dr. Rajesh Kulkarni, MD Pediatrics",
            specialty = "Pediatrics",
            languages = "Hindi, English, Marathi",
            availability = "Mon–Sat • 10:00 AM – 6:00 PM",
            feeLabel = "Child Care Consult",
            phone = "104",
            consultUrl = "https://esanjeevani.mohfw.gov.in/"
        ),
        TeleDoctor(
            id = "doc_ananya",
            name = "Dr. Ananya Nair, MS OBGYN",
            specialty = "Women & Maternal Health",
            languages = "English, Hindi, Malayalam",
            availability = "Mon–Sat • 9:30 AM – 5:30 PM",
            feeLabel = "Maternal Tele-Care",
            phone = "104",
            consultUrl = "https://esanjeevani.mohfw.gov.in/"
        ),
        TeleDoctor(
            id = "doc_telemanas",
            name = "Tele-MANAS Mental Health Counsellors",
            specialty = "Mental Health",
            languages = "Hindi, English, 20+ Languages",
            availability = "24×7 Toll-Free National Helpline",
            feeLabel = "Free 24×7 Helpline",
            phone = "14416",
            consultUrl = "https://telemanas.mohfw.gov.in/"
        )
    )

    val medicines: List<MedicineSafetyItem> = listOf(
        MedicineSafetyItem(
            id = "med_paracetamol",
            name = "Paracetamol (Acetaminophen)",
            genericName = "Paracetamol 500mg",
            category = "OTC",
            commonUse = "Mild fever and body ache relief.",
            safetyNote = "Never exceed recommended adult daily limits or combine multiple cold syrups containing paracetamol.",
            contraindications = "Caution in liver disease, chronic alcohol use, and weight-based dosing required for children.",
            isRxOnly = false
        ),
        MedicineSafetyItem(
            id = "med_ors",
            name = "WHO-ORS Oral Rehydration Salts",
            genericName = "Sodium Chloride + Potassium + Glucose",
            category = "OTC",
            commonUse = "Rehydration during diarrhea, vomiting, or heat exhaustion.",
            safetyNote = "Mix one full sachet strictly in 1 litre of clean boiled/cooled water. Discard unused solution after 24 hours.",
            contraindications = "Seek doctor advice in severe kidney disease or persistent inability to drink.",
            isRxOnly = false
        ),
        MedicineSafetyItem(
            id = "med_cetirizine",
            name = "Cetirizine",
            genericName = "Cetirizine 10mg",
            category = "OTC",
            commonUse = "Allergic sneezing, itching, or mild hives.",
            safetyNote = "May cause drowsiness — avoid driving or operating machinery after taking.",
            contraindications = "Consult a doctor during pregnancy, breastfeeding, or kidney impairment.",
            isRxOnly = false
        ),
        MedicineSafetyItem(
            id = "med_azithromycin",
            name = "Azithromycin / Amoxicillin (Antibiotics)",
            genericName = "Prescription Antibacterials",
            category = "Rx Only",
            commonUse = "Doctor-diagnosed bacterial infections ONLY — does NOT treat viral colds or flu.",
            safetyNote = "NEVER self-medicate antibiotics. Misuse causes dangerous antibiotic resistance and side effects.",
            contraindications = "Requires valid doctor prescription, allergy screening, and completion of full prescribed course.",
            isRxOnly = true
        ),
        MedicineSafetyItem(
            id = "med_ibuprofen",
            name = "Ibuprofen / Diclofenac (NSAIDs)",
            genericName = "Anti-inflammatory pain relievers",
            category = "Rx / Caution",
            commonUse = "Inflammatory pain when recommended by a clinician.",
            safetyNote = "Avoid in suspected dengue fever (bleeding risk) and always take after food only if advised.",
            contraindications = "Avoid in stomach ulcers, kidney disease, asthma flare-ups, third-trimester pregnancy, or dengue.",
            isRxOnly = true
        ),
        MedicineSafetyItem(
            id = "med_steroids",
            name = "Oral Steroids (Prednisolone / Dexamethasone)",
            genericName = "Systemic Corticosteroids",
            category = "Rx Only",
            commonUse = "Severe clinician-monitored inflammatory or allergic conditions.",
            safetyNote = "Strictly prescription-only. Never start or abruptly stop without doctor supervision.",
            contraindications = "Can dangerously spike blood sugar, blood pressure, and infection risk (e.g. fungal infections).",
            isRxOnly = true
        )
    )
}
