package com.example

import com.example.data.NearbyFacilitiesService
import com.example.domain.SafetyRuleEngine
import com.example.domain.VoiceCommandRouter
import com.example.domain.VoiceIntent
import com.example.voice.WakeWordMatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

  @Test
  fun safetyRuleEngine_passesAllSixClinicalScenarios() {
    val results = SafetyRuleEngine.runAllSixScenarios()
    assertEquals(6, results.size)
    assertTrue(
      "Expected all 6 clinical safety scenarios to pass: ${results.filterNot { it.passed }}",
      results.all { it.passed }
    )
  }

  @Test
  fun voiceCommandRouter_enforcesTenIntentsAndSymptomProtectionPrecedence() {
    // Tier 1: Red-flag override even if navigation words exist
    assertEquals(
      VoiceIntent.EMERGENCY_SOS,
      VoiceCommandRouter.route("I have chest pain near hospital").intent
    )
    // Tier 2: Explicit symptom assessment routing
    assertEquals(
      VoiceIntent.SYMPTOM_ASSESSMENT,
      VoiceCommandRouter.route("Start symptom assessment please").intent
    )
    // Tier 3: Symptom-protection precedence prevents passive directory misrouting
    assertEquals(
      VoiceIntent.GENERAL_HEALTH_CHAT,
      VoiceCommandRouter.route("I have fever and headache, which medicine should I take").intent
    )
    // Tier 4: Explicit navigation commands
    assertEquals(VoiceIntent.NEARBY_FACILITIES, VoiceCommandRouter.route("Show nearby hospital").intent)
    assertEquals(VoiceIntent.TELE_DOCTORS, VoiceCommandRouter.route("Talk to tele doctor").intent)
    assertEquals(VoiceIntent.MEDICINE_GUIDE, VoiceCommandRouter.route("Open medicine guide").intent)
    assertEquals(VoiceIntent.HEALTH_RECORDS, VoiceCommandRouter.route("Open my health records").intent)
    assertEquals(VoiceIntent.CLINICAL_SUMMARY, VoiceCommandRouter.route("Share clinical summary").intent)
    assertEquals(VoiceIntent.MENTAL_WELLNESS, VoiceCommandRouter.route("Open mental wellness").intent)
    assertEquals(VoiceIntent.SETTINGS, VoiceCommandRouter.route("Open settings").intent)
  }

  @Test
  fun honestSosLocationMessage_emitsZeroFabricatedCoordinatesOnManualEntry() {
    val msg = SafetyRuleEngine.buildHonestSosMessage(
      liveLatitude = null,
      liveLongitude = null,
      resolvedAddress = null,
      manualLandmark = "Near Rampur Panchayat Bhavan",
      isHindi = false
    )
    assertTrue(msg.contains("Near Rampur Panchayat Bhavan"))
    assertFalse("Manual SOS message must NEVER fabricate maps.google.com links", msg.contains("maps.google.com"))
    assertFalse("Manual SOS message must NEVER fabricate Live GPS coordinates", msg.contains("Live GPS:"))
  }

  @Test
  fun haversineDistance_computesAccurateKilometers() {
    // New Delhi to Jaipur is ~240-265 km straight line
    val km = SafetyRuleEngine.haversineKm(28.5672, 77.2100, 26.9061, 75.8169)
    assertTrue("Expected ~230 km, got $km", km in 200.0..260.0)
  }

  @Test
  fun wakeWordMatcher_detectsAndStripsBilingualHeyDoctor() {
    assertTrue(WakeWordMatcher.containsWakePhrase("Hey Doctor"))
    assertTrue(WakeWordMatcher.containsWakePhrase("hey doctor mere sar mein dard hai"))
    assertTrue(WakeWordMatcher.containsWakePhrase("हे डॉक्टर बुखार है"))
    assertFalse(WakeWordMatcher.containsWakePhrase("show nearby clinic"))
    assertEquals("mere sar mein dard hai", WakeWordMatcher.stripWakePhrase("Hey Doctor, mere sar mein dard hai"))
    assertEquals("बुखार है", WakeWordMatcher.stripWakePhrase("हे डॉक्टर बुखार है"))
  }

  @Test
  fun nearbyFacilitiesBuilder_deduplicatesMapsAndSortsByHaversineDistance() {
    val raw = listOf(
      NearbyFacilitiesService.RawOsmPlace(
        id = 101L,
        latitude = 28.6200,
        longitude = 77.2200,
        tags = mapOf(
          "amenity" to "hospital",
          "name" to "Farther City Hospital",
          "addr:city" to "New Delhi",
          "phone" to "+91-11-22223333",
          "opening_hours" to "24/7"
        )
      ),
      NearbyFacilitiesService.RawOsmPlace(
        id = 102L,
        latitude = 28.6010,
        longitude = 77.2010,
        tags = mapOf(
          "amenity" to "clinic",
          "name" to "Closest Family Clinic",
          "addr:street" to "MG Road",
          "addr:city" to "New Delhi"
        )
      ),
      NearbyFacilitiesService.RawOsmPlace(
        id = 103L,
        latitude = 28.6010,
        longitude = 77.2010,
        tags = mapOf(
          "amenity" to "clinic",
          "name" to "Closest Family Clinic"
        )
      )
    )
    val parsed = NearbyFacilitiesService.buildFacilitiesFromRaw(raw, 28.6000, 77.2000)
    assertEquals(2, parsed.size)
    assertEquals("Closest Family Clinic", parsed[0].name)
    assertEquals("Clinic", parsed[0].type)
    assertEquals("MG Road, New Delhi", parsed[0].address)
    assertEquals("Farther City Hospital", parsed[1].name)
    assertTrue(parsed[1].open24x7)
  }

  @Test
  fun googlePlacesBuilder_mapsTypesRatingsOpenNowAndSortsByDistance() {
    assertFalse(NearbyFacilitiesService.isGooglePlacesApiKeyConfigured(""))
    assertFalse(NearbyFacilitiesService.isGooglePlacesApiKeyConfigured("MY_GOOGLE_PLACES_API_KEY"))
    assertTrue(NearbyFacilitiesService.isGooglePlacesApiKeyConfigured("AIzaSyTestKeyExample123"))

    val raw = listOf(
      NearbyFacilitiesService.RawGooglePlace(
        id = "ChIJ1",
        displayName = "Apollo Multi-Specialty Hospital",
        formattedAddress = "Mathura Rd, Sarita Vihar, New Delhi, Delhi 110076, India",
        latitude = 28.5400,
        longitude = 77.2830,
        primaryType = "hospital",
        types = listOf("hospital", "health"),
        phone = "011 7179 1090",
        openNow = true,
        rating = 4.6,
        userRatingCount = 1240
      ),
      NearbyFacilitiesService.RawGooglePlace(
        id = "ChIJ2",
        displayName = "Care Plus Clinic",
        formattedAddress = "Block B, Lajpat Nagar, New Delhi, Delhi 110024, India",
        latitude = 28.5660,
        longitude = 77.2430,
        primaryType = "medical_clinic",
        types = listOf("medical_clinic", "doctor"),
        phone = "011 4141 2222",
        openNow = false,
        rating = 4.3,
        userRatingCount = 85
      )
    )
    val facilities = NearbyFacilitiesService.buildFacilitiesFromGooglePlaces(raw, 28.5670, 77.2400)
    assertEquals(2, facilities.size)
    assertEquals("Care Plus Clinic", facilities[0].name)
    assertEquals("Clinic", facilities[0].type)
    assertEquals(false, facilities[0].isOpenNow)
    assertEquals(4.3, facilities[0].rating!!, 0.01)
    assertEquals("Google Places", facilities[0].sourceLabel)
    assertEquals("Apollo Multi-Specialty Hospital", facilities[1].name)
    assertEquals("Hospital", facilities[1].type)
    assertEquals(true, facilities[1].isOpenNow)
  }

  @Test
  fun nearbyFacilities_enforcesStrictTenKmRadiusAndHealthcareTags() {
    val raw = listOf(
      NearbyFacilitiesService.RawOsmPlace(
        id = 201L,
        latitude = 28.6050, // ~0.7 km away
        longitude = 77.2050,
        tags = mapOf("healthcare" to "clinic", "name" to "Local Healthcare Clinic")
      ),
      NearbyFacilitiesService.RawOsmPlace(
        id = 202L,
        latitude = 28.7500, // ~17 km away -> MUST be excluded by 10 km filter
        longitude = 77.2000,
        tags = mapOf("amenity" to "hospital", "name" to "Distant Hospital 17km")
      )
    )
    val built = NearbyFacilitiesService.buildFacilitiesFromRaw(raw, 28.6000, 77.2000)
    val within10Km = NearbyFacilitiesService.filterWithinRadius(built, 28.6000, 77.2000, 10.0)
    assertEquals(1, within10Km.size)
    assertEquals("Local Healthcare Clinic", within10Km[0].name)
    assertEquals("Clinic", within10Km[0].type)
    assertEquals("", within10Km[0].phone)
  }
}
