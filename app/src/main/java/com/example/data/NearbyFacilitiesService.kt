package com.example.data

import android.content.Context
import android.location.Geocoder
import android.util.Log
import com.example.BuildConfig
import com.example.domain.HealthFacility
import com.example.domain.SafetyRuleEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import kotlin.math.cos

data class NearbyFacilitiesFetchResult(
    val facilities: List<HealthFacility>,
    val sourceLabel: String,
    val usedGooglePlaces: Boolean,
    val statusMessage: String
)

/**
 * Fetches REAL nearby hospitals, clinics, doctors, and pharmacies strictly within 10 km
 * of the user's GPS coordinates.
 *
 * 1. Primary: Google Places API (New) (`places:searchNearby` + `places:searchText`) when
 *    `BuildConfig.GOOGLE_PLACES_API_KEY` is configured via AI Studio Secrets.
 * 2. Fallback A: OpenStreetMap Overpass API querying `nwr` (nodes, ways, relations) for BOTH
 *    `amenity` and `healthcare` tags across multiple reliable public mirrors.
 * 3. Fallback B: OpenStreetMap Nominatim bounded 10 km search (`hospital`, `clinic`, `pharmacy`)
 *    so real nearby hospitals & clinics still load even if Overpass is rate-limited.
 */
object NearbyFacilitiesService {

    private const val TAG = "NearbyFacilitiesSvc"
    const val DEFAULT_RADIUS_METERS = 10_000
    const val MAX_RADIUS_KM = 10.0

    private const val PLACES_NEARBY_URL = "https://places.googleapis.com/v1/places:searchNearby"
    private const val PLACES_TEXT_URL = "https://places.googleapis.com/v1/places:searchText"
    private const val PLACES_FIELD_MASK =
        "places.id,places.displayName,places.formattedAddress,places.location," +
            "places.primaryType,places.types,places.nationalPhoneNumber," +
            "places.internationalPhoneNumber,places.regularOpeningHours.openNow," +
            "places.rating,places.userRatingCount"
    private const val PLACEHOLDER_KEY = "MY_GOOGLE_PLACES_API_KEY"

    private val overpassEndpoints = listOf(
        "https://overpass-api.de/api/interpreter",
        "https://overpass.kumi.systems/api/interpreter",
        "https://maps.mail.ru/osm/tools/overpass/api/interpreter",
        "https://overpass.private.coffee/api/interpreter"
    )

    fun isGooglePlacesApiKeyConfigured(key: String = BuildConfig.GOOGLE_PLACES_API_KEY): Boolean {
        val trimmed = key.trim()
        return trimmed.isNotEmpty() && trimmed != PLACEHOLDER_KEY
    }

    /**
     * Reverse-geocodes (lat, lng) to a clean human-readable area/city string.
     * Uses Android Geocoder first, with OpenStreetMap Nominatim reverse API as reliable fallback.
     */
    suspend fun reverseGeocode(context: Context, latitude: Double, longitude: Double): String? =
        withContext(Dispatchers.IO) {
            // 1. Native Android Geocoder
            try {
                if (Geocoder.isPresent()) {
                    val geocoder = Geocoder(context, Locale.getDefault())
                    @Suppress("DEPRECATION")
                    val results = geocoder.getFromLocation(latitude, longitude, 1)
                    val addr = results?.firstOrNull()
                    if (addr != null) {
                        val compact = listOfNotNull(
                            addr.subLocality,
                            addr.locality ?: addr.subAdminArea,
                            addr.adminArea
                        ).distinct().filter { it.isNotBlank() }.joinToString(", ")
                        if (compact.isNotBlank()) return@withContext compact
                        val full = addr.getAddressLine(0)
                        if (!full.isNullOrBlank()) return@withContext full
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Android reverse Geocoder failed", e)
            }

            // 2. Reliable OpenStreetMap Nominatim reverse geocoding fallback
            try {
                val urlStr = String.format(
                    Locale.US,
                    "https://nominatim.openstreetmap.org/reverse?format=json&lat=%.6f&lon=%.6f&zoom=14&addressdetails=1",
                    latitude,
                    longitude
                )
                val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8_000
                    readTimeout = 10_000
                    setRequestProperty("User-Agent", "MyDoctorAndroidApp/1.0 (FamilyHealthCompanion)")
                    setRequestProperty("Accept-Language", "en")
                }
                try {
                    if (conn.responseCode in 200..299) {
                        val text = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
                        val obj = JSONObject(text)
                        val addr = obj.optJSONObject("address")
                        if (addr != null) {
                            val area = addr.optString("suburb")
                                .ifBlank { addr.optString("neighbourhood") }
                                .ifBlank { addr.optString("quarter") }
                                .ifBlank { addr.optString("town") }
                                .ifBlank { addr.optString("village") }
                            val city = addr.optString("city")
                                .ifBlank { addr.optString("state_district") }
                                .ifBlank { addr.optString("county") }
                            val state = addr.optString("state")
                            val compact = listOf(area, city, state)
                                .filter { it.isNotBlank() }
                                .distinct()
                                .joinToString(", ")
                            if (compact.isNotBlank()) return@withContext compact
                        }
                        val display = obj.optString("display_name")
                        if (display.isNotBlank()) {
                            return@withContext display.split(",").take(3).joinToString(",").trim()
                        }
                    }
                } finally {
                    conn.disconnect()
                }
            } catch (e: Exception) {
                Log.w(TAG, "Nominatim reverse geocode failed", e)
            }
            null
        }

    suspend fun fetchNearbyFacilities(
        latitude: Double,
        longitude: Double,
        radiusMeters: Int = DEFAULT_RADIUS_METERS
    ): Result<NearbyFacilitiesFetchResult> = withContext(Dispatchers.IO) {
        val maxKm = radiusMeters / 1000.0
        val apiKey = BuildConfig.GOOGLE_PLACES_API_KEY.trim()

        // 1. Primary: Google Places API (New) Nearby Search (strictly within radiusMeters)
        if (isGooglePlacesApiKeyConfigured(apiKey)) {
            val googleResult = fetchFromGooglePlacesNearby(
                apiKey = apiKey,
                latitude = latitude,
                longitude = longitude,
                radiusMeters = radiusMeters.toDouble().coerceIn(500.0, 50_000.0)
            )
            googleResult.onSuccess { list ->
                val withinRadius = filterWithinRadius(list, latitude, longitude, maxKm)
                if (withinRadius.isNotEmpty()) {
                    return@withContext Result.success(
                        NearbyFacilitiesFetchResult(
                            facilities = withinRadius,
                            sourceLabel = "Google Places",
                            usedGooglePlaces = true,
                            statusMessage = "Showing ${withinRadius.size} hospitals & clinics within ${maxKm.toInt()} km"
                        )
                    )
                }
            }.onFailure { err ->
                Log.w(TAG, "Google Places Nearby Search failed; trying OSM Overpass/Nominatim", err)
            }
        }

        // 2. Fallback A: OpenStreetMap Overpass API (both amenity + healthcare tags, nodes/ways/relations)
        val osmResult = fetchFromOverpass(latitude, longitude, radiusMeters)
        val osmList = osmResult.getOrNull().orEmpty()
        val osmWithin = filterWithinRadius(osmList, latitude, longitude, maxKm)
        if (osmWithin.isNotEmpty()) {
            return@withContext Result.success(
                NearbyFacilitiesFetchResult(
                    facilities = osmWithin,
                    sourceLabel = "OpenStreetMap",
                    usedGooglePlaces = false,
                    statusMessage = "Showing ${osmWithin.size} hospitals & clinics within ${maxKm.toInt()} km"
                )
            )
        }

        // 3. Fallback B: OpenStreetMap Nominatim bounded 10 km search (hospitals + clinics + pharmacies)
        val nomResult = fetchFromNominatimBounded(latitude, longitude, maxKm)
        nomResult.fold(
            onSuccess = { list ->
                val within = filterWithinRadius(list, latitude, longitude, maxKm)
                Result.success(
                    NearbyFacilitiesFetchResult(
                        facilities = within,
                        sourceLabel = "OpenStreetMap",
                        usedGooglePlaces = false,
                        statusMessage = if (within.isNotEmpty()) {
                            "Showing ${within.size} hospitals & clinics within ${maxKm.toInt()} km"
                        } else {
                            "No mapped hospitals or clinics found within ${maxKm.toInt()} km. Tap 'Open All Nearby Hospitals in Google Maps' below."
                        }
                    )
                )
            },
            onFailure = { err ->
                if (osmResult.isSuccess) {
                    Result.success(
                        NearbyFacilitiesFetchResult(
                            facilities = emptyList(),
                            sourceLabel = "OpenStreetMap",
                            usedGooglePlaces = false,
                            statusMessage = "No mapped hospitals or clinics found within ${maxKm.toInt()} km. Tap 'Open All Nearby Hospitals in Google Maps' below."
                        )
                    )
                } else {
                    Result.failure(err)
                }
            }
        )
    }

    suspend fun searchFacilitiesByText(
        context: Context,
        areaQuery: String
    ): Result<Pair<Pair<Double, Double>?, NearbyFacilitiesFetchResult>> = withContext(Dispatchers.IO) {
        val clean = areaQuery.trim()
        val coords = geocodeAreaName(context, clean)

        if (coords != null) {
            val nearby = fetchNearbyFacilities(coords.first, coords.second, DEFAULT_RADIUS_METERS)
            nearby.onSuccess { res ->
                return@withContext Result.success(coords to res)
            }
        }

        val apiKey = BuildConfig.GOOGLE_PLACES_API_KEY.trim()
        if (isGooglePlacesApiKeyConfigured(apiKey)) {
            val textRes = fetchFromGooglePlacesText(
                apiKey = apiKey,
                query = "hospitals and clinics in $clean",
                originLat = coords?.first,
                originLng = coords?.second
            )
            textRes.onSuccess { list ->
                if (list.isNotEmpty()) {
                    val anchor = coords ?: Pair(list.first().latitude, list.first().longitude)
                    val within = filterWithinRadius(list, anchor.first, anchor.second, MAX_RADIUS_KM)
                    return@withContext Result.success(
                        anchor to NearbyFacilitiesFetchResult(
                            facilities = within,
                            sourceLabel = "Google Places",
                            usedGooglePlaces = true,
                            statusMessage = "Showing ${within.size} hospitals & clinics within 10 km of $clean"
                        )
                    )
                }
            }
        }

        Result.failure(IllegalStateException("Could not find clinics or hospitals near \"$clean\""))
    }

    internal fun filterWithinRadius(
        facilities: List<HealthFacility>,
        originLat: Double,
        originLng: Double,
        maxKm: Double
    ): List<HealthFacility> {
        return facilities
            .filter { SafetyRuleEngine.haversineKm(originLat, originLng, it.latitude, it.longitude) <= maxKm }
            .sortedBy { SafetyRuleEngine.haversineKm(originLat, originLng, it.latitude, it.longitude) }
    }

    private fun fetchFromGooglePlacesNearby(
        apiKey: String,
        latitude: Double,
        longitude: Double,
        radiusMeters: Double
    ): Result<List<HealthFacility>> {
        // Use strictly valid Google Places API (New) Table A healthcare types
        val primaryTypes = listOf("hospital", "doctor", "pharmacy", "dental_clinic")
        val firstAttempt = executeGoogleNearbyPayload(apiKey, latitude, longitude, radiusMeters, primaryTypes)
        if (firstAttempt.isSuccess) {
            val combined = firstAttempt.getOrNull().orEmpty().toMutableList()
            // Also include clinics via text search constrained to the same 10 km circle if needed
            val clinicRes = fetchFromGooglePlacesText(
                apiKey = apiKey,
                query = "clinic",
                originLat = latitude,
                originLng = longitude,
                radiusMeters = radiusMeters
            ).getOrNull().orEmpty()
            if (clinicRes.isNotEmpty()) {
                combined.addAll(clinicRes)
            }
            return Result.success(deduplicateFacilities(combined, latitude, longitude))
        }
        // Fallback with core hospital + doctor + pharmacy types
        return executeGoogleNearbyPayload(apiKey, latitude, longitude, radiusMeters, listOf("hospital", "doctor", "pharmacy"))
    }

    private fun executeGoogleNearbyPayload(
        apiKey: String,
        latitude: Double,
        longitude: Double,
        radiusMeters: Double,
        includedTypes: List<String>
    ): Result<List<HealthFacility>> {
        return try {
            val payload = JSONObject().apply {
                put("includedTypes", JSONArray(includedTypes))
                put("maxResultCount", 20)
                put("rankPreference", "DISTANCE")
                put(
                    "locationRestriction",
                    JSONObject().apply {
                        put(
                            "circle",
                            JSONObject().apply {
                                put(
                                    "center",
                                    JSONObject().apply {
                                        put("latitude", latitude)
                                        put("longitude", longitude)
                                    }
                                )
                                put("radius", radiusMeters)
                            }
                        )
                    }
                )
            }
            postGooglePlacesRequest(PLACES_NEARBY_URL, apiKey, payload.toString(), latitude, longitude)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun fetchFromGooglePlacesText(
        apiKey: String,
        query: String,
        originLat: Double?,
        originLng: Double?,
        radiusMeters: Double = 10_000.0
    ): Result<List<HealthFacility>> {
        return try {
            val payload = JSONObject().apply {
                put("textQuery", query)
                put("maxResultCount", 20)
                if (originLat != null && originLng != null) {
                    put(
                        "locationBias",
                        JSONObject().apply {
                            put(
                                "circle",
                                JSONObject().apply {
                                    put(
                                        "center",
                                        JSONObject().apply {
                                            put("latitude", originLat)
                                            put("longitude", originLng)
                                        }
                                    )
                                    put("radius", radiusMeters)
                                }
                            )
                        }
                    )
                }
            }
            postGooglePlacesRequest(PLACES_TEXT_URL, apiKey, payload.toString(), originLat, originLng)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun postGooglePlacesRequest(
        endpoint: String,
        apiKey: String,
        jsonBody: String,
        originLat: Double?,
        originLng: Double?
    ): Result<List<HealthFacility>> {
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 10_000
            readTimeout = 14_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("X-Goog-Api-Key", apiKey)
            setRequestProperty("X-Goog-FieldMask", PLACES_FIELD_MASK)
        }
        return try {
            conn.outputStream.use { it.write(jsonBody.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            if (code in 200..299) {
                val responseText = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
                Result.success(parseGooglePlacesResponse(responseText, originLat, originLng))
            } else {
                val errBody = runCatching {
                    conn.errorStream?.let { BufferedReader(InputStreamReader(it)).use { r -> r.readText() } }
                }.getOrNull().orEmpty()
                Result.failure(IllegalStateException("Google Places HTTP $code: ${errBody.take(180)}"))
            }
        } finally {
            conn.disconnect()
        }
    }

    private fun fetchFromOverpass(
        latitude: Double,
        longitude: Double,
        radiusMeters: Int
    ): Result<List<HealthFacility>> {
        // Query nodes, ways, AND relations for BOTH amenity & healthcare tags within 10 km!
        val query = """
            [out:json][timeout:18];
            (
              nwr["amenity"~"^(hospital|clinic|doctors|pharmacy)$"](around:$radiusMeters,$latitude,$longitude);
              nwr["healthcare"~"^(hospital|clinic|doctor|centre|pharmacy)$"](around:$radiusMeters,$latitude,$longitude);
            );
            out center 120;
        """.trimIndent()

        var lastError: Exception? = null
        for (endpoint in overpassEndpoints) {
            try {
                val url = URL(endpoint)
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 10_000
                    readTimeout = 18_000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                    setRequestProperty("User-Agent", "MyDoctorAndroidApp/1.0 (FamilyHealthCompanion)")
                }
                val body = "data=${URLEncoder.encode(query, "UTF-8")}"
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }

                val code = conn.responseCode
                if (code in 200..299) {
                    val responseText = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
                    conn.disconnect()
                    val parsed = parseOverpassResponse(responseText, latitude, longitude)
                    return Result.success(parsed)
                } else {
                    conn.disconnect()
                    lastError = IllegalStateException("HTTP $code from Overpass ($endpoint)")
                }
            } catch (e: Exception) {
                Log.w(TAG, "Overpass endpoint $endpoint failed", e)
                lastError = e
            }
        }
        return Result.failure(lastError ?: IllegalStateException("Unable to fetch nearby clinics/hospitals"))
    }

    /**
     * Bounded OpenStreetMap Nominatim search inside the exact 10 km bounding box around (lat, lng).
     * Runs if Overpass mirrors are busy/rate-limited so users still get real nearby hospitals & clinics.
     */
    private fun fetchFromNominatimBounded(
        latitude: Double,
        longitude: Double,
        radiusKm: Double
    ): Result<List<HealthFacility>> {
        val deltaLat = radiusKm / 111.0
        val cosLat = cos(Math.toRadians(latitude)).coerceAtLeast(0.1)
        val deltaLng = radiusKm / (111.0 * cosLat)
        val minLon = longitude - deltaLng
        val maxLon = longitude + deltaLng
        val minLat = latitude - deltaLat
        val maxLat = latitude + deltaLat
        val viewbox = String.format(Locale.US, "%.5f,%.5f,%.5f,%.5f", minLon, maxLat, maxLon, minLat)

        val collected = mutableListOf<HealthFacility>()
        var anySuccess = false
        var lastError: Exception? = null

        val queries = listOf("hospital" to "Hospital", "clinic" to "Clinic", "pharmacy" to "Pharmacy")
        for ((q, fallbackType) in queries) {
            try {
                val urlStr = "https://nominatim.openstreetmap.org/search" +
                    "?q=${URLEncoder.encode(q, "UTF-8")}" +
                    "&format=json&addressdetails=1&extratags=1&limit=25&bounded=1&viewbox=$viewbox"
                val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 9_000
                    readTimeout = 12_000
                    setRequestProperty("User-Agent", "MyDoctorAndroidApp/1.0 (FamilyHealthCompanion)")
                    setRequestProperty("Accept-Language", "en")
                }
                try {
                    if (conn.responseCode in 200..299) {
                        anySuccess = true
                        val text = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
                        collected.addAll(parseNominatimArray(text, fallbackType))
                    }
                } finally {
                    conn.disconnect()
                }
            } catch (e: Exception) {
                Log.w(TAG, "Nominatim bounded query '$q' failed", e)
                lastError = e
            }
        }

        return if (anySuccess) {
            Result.success(deduplicateFacilities(collected, latitude, longitude))
        } else {
            Result.failure(lastError ?: IllegalStateException("Unable to load nearby hospitals"))
        }
    }

    private fun parseNominatimArray(jsonArrayStr: String, fallbackType: String): List<HealthFacility> {
        val arr = JSONArray(jsonArrayStr)
        val out = mutableListOf<HealthFacility>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val lat = obj.optString("lat").toDoubleOrNull() ?: continue
            val lon = obj.optString("lon").toDoubleOrNull() ?: continue
            val displayName = obj.optString("display_name").trim()
            val rawName = obj.optString("name").trim()
                .ifBlank { displayName.substringBefore(",").trim() }
            if (rawName.isBlank()) continue

            val addrObj = obj.optJSONObject("address")
            val city = addrObj?.optString("city").orEmpty()
                .ifBlank { addrObj?.optString("town").orEmpty() }
                .ifBlank { addrObj?.optString("suburb").orEmpty() }
                .ifBlank { addrObj?.optString("state_district").orEmpty() }
                .ifBlank { "Nearby" }

            val extra = obj.optJSONObject("extratags")
            val realPhone = extra?.optString("phone").orEmpty()
                .ifBlank { extra?.optString("contact:phone").orEmpty() }
                .ifBlank { extra?.optString("contact:mobile").orEmpty() }
                .ifBlank { extra?.optString("mobile").orEmpty() }
                .split(";", ",").first().trim()

            out.add(
                HealthFacility(
                    id = "nom_${obj.optLong("place_id", i.toLong())}",
                    name = rawName,
                    type = fallbackType,
                    city = city,
                    address = displayName.ifBlank { String.format(Locale.US, "%.4f, %.4f", lat, lon) },
                    phone = realPhone,
                    latitude = lat,
                    longitude = lon,
                    open24x7 = false,
                    sourceLabel = "OpenStreetMap"
                )
            )
        }
        return out
    }

    private fun deduplicateFacilities(
        items: List<HealthFacility>,
        originLat: Double,
        originLng: Double
    ): List<HealthFacility> {
        val seen = mutableSetOf<String>()
        return items.filter { fac ->
            val key = "${fac.name.lowercase().trim()}_${(fac.latitude * 500).toInt()}_${(fac.longitude * 500).toInt()}"
            seen.add(key)
        }.sortedBy { SafetyRuleEngine.haversineKm(originLat, originLng, it.latitude, it.longitude) }
    }

    internal data class RawGooglePlace(
        val id: String,
        val displayName: String,
        val formattedAddress: String,
        val latitude: Double,
        val longitude: Double,
        val primaryType: String,
        val types: List<String>,
        val phone: String,
        val openNow: Boolean?,
        val rating: Double?,
        val userRatingCount: Int?
    )

    internal fun parseGooglePlacesResponse(
        jsonString: String,
        originLat: Double?,
        originLng: Double?
    ): List<HealthFacility> {
        val root = JSONObject(jsonString)
        val places = root.optJSONArray("places") ?: return emptyList()
        val raw = mutableListOf<RawGooglePlace>()

        for (i in 0 until places.length()) {
            val p = places.optJSONObject(i) ?: continue
            val name = p.optJSONObject("displayName")?.optString("text").orEmpty().trim()
            val loc = p.optJSONObject("location") ?: continue
            val lat = loc.optDouble("latitude", Double.NaN)
            val lng = loc.optDouble("longitude", Double.NaN)
            if (name.isBlank() || lat.isNaN() || lng.isNaN()) continue

            val typesArr = p.optJSONArray("types")
            val types = buildList {
                if (typesArr != null) {
                    for (t in 0 until typesArr.length()) {
                        add(typesArr.optString(t))
                    }
                }
            }
            val opening = p.optJSONObject("regularOpeningHours")
            val openNow = if (opening != null && opening.has("openNow")) opening.optBoolean("openNow") else null
            val rating = if (p.has("rating")) p.optDouble("rating") else null
            val ratingCount = if (p.has("userRatingCount")) p.optInt("userRatingCount") else null
            val phone = p.optString("nationalPhoneNumber")
                .ifBlank { p.optString("internationalPhoneNumber") }
                .trim()

            raw.add(
                RawGooglePlace(
                    id = p.optString("id").ifBlank { "gp_$i" },
                    displayName = name,
                    formattedAddress = p.optString("formattedAddress"),
                    latitude = lat,
                    longitude = lng,
                    primaryType = p.optString("primaryType"),
                    types = types,
                    phone = phone,
                    openNow = openNow,
                    rating = rating,
                    userRatingCount = ratingCount
                )
            )
        }
        return buildFacilitiesFromGooglePlaces(raw, originLat, originLng)
    }

    internal fun buildFacilitiesFromGooglePlaces(
        rawPlaces: List<RawGooglePlace>,
        originLat: Double?,
        originLng: Double?
    ): List<HealthFacility> {
        val seen = mutableSetOf<String>()
        val results = mutableListOf<HealthFacility>()

        for (place in rawPlaces) {
            if (place.displayName.isBlank()) continue
            val dedupKey = "${place.displayName.lowercase()}_${(place.latitude * 1000).toInt()}_${(place.longitude * 1000).toInt()}"
            if (!seen.add(dedupKey)) continue

            val primary = place.primaryType.lowercase()
            val allTypes = place.types.map { it.lowercase() }
            val typeLabel = when {
                primary.contains("hospital") || "hospital" in allTypes -> "Hospital"
                primary.contains("pharmacy") || primary.contains("drugstore") || "pharmacy" in allTypes -> "Pharmacy"
                primary.contains("clinic") || "medical_clinic" in allTypes || "dental_clinic" in allTypes -> "Clinic"
                primary.contains("doctor") || primary.contains("dentist") || "doctor" in allTypes -> "Doctor / Clinic"
                else -> "Health Center"
            }

            val addressParts = place.formattedAddress.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            val city = when {
                addressParts.size >= 3 -> addressParts[addressParts.size - 3]
                addressParts.size == 2 -> addressParts[0]
                else -> "Nearby"
            }

            results.add(
                HealthFacility(
                    id = "gplace_${place.id}",
                    name = place.displayName,
                    type = typeLabel,
                    city = city,
                    address = place.formattedAddress.ifBlank {
                        "Near ${String.format(Locale.US, "%.4f, %.4f", place.latitude, place.longitude)}"
                    },
                    phone = place.phone.trim(),
                    latitude = place.latitude,
                    longitude = place.longitude,
                    open24x7 = false,
                    rating = place.rating,
                    userRatingCount = place.userRatingCount,
                    isOpenNow = place.openNow,
                    sourceLabel = "Google Places"
                )
            )
        }

        return if (originLat != null && originLng != null) {
            results.sortedBy {
                SafetyRuleEngine.haversineKm(originLat, originLng, it.latitude, it.longitude)
            }
        } else {
            results
        }
    }

    suspend fun geocodeAreaName(context: Context, areaQuery: String): Pair<Double, Double>? =
        withContext(Dispatchers.IO) {
            val trimmed = areaQuery.trim()
            if (trimmed.isEmpty()) return@withContext null

            try {
                if (Geocoder.isPresent()) {
                    val geocoder = Geocoder(context, Locale.getDefault())
                    @Suppress("DEPRECATION")
                    val results = geocoder.getFromLocationName(trimmed, 1)
                    val first = results?.firstOrNull()
                    if (first != null) {
                        return@withContext Pair(first.latitude, first.longitude)
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Android Geocoder lookup failed for $trimmed", e)
            }

            try {
                val encoded = URLEncoder.encode(trimmed, "UTF-8")
                val url = URL("https://nominatim.openstreetmap.org/search?q=$encoded&format=json&limit=1")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8_000
                    readTimeout = 10_000
                    setRequestProperty("User-Agent", "MyDoctorAndroidApp/1.0 (FamilyHealthCompanion)")
                }
                try {
                    if (conn.responseCode in 200..299) {
                        val text = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
                        val arr = JSONArray(text)
                        if (arr.length() > 0) {
                            val obj = arr.getJSONObject(0)
                            val lat = obj.optString("lat").toDoubleOrNull()
                            val lon = obj.optString("lon").toDoubleOrNull()
                            if (lat != null && lon != null) return@withContext Pair(lat, lon)
                        }
                    }
                } finally {
                    conn.disconnect()
                }
            } catch (e: Exception) {
                Log.w(TAG, "Nominatim lookup failed for $trimmed", e)
            }
            null
        }

    internal data class RawOsmPlace(
        val id: Long,
        val latitude: Double,
        val longitude: Double,
        val tags: Map<String, String>
    )

    internal fun parseOverpassResponse(
        jsonString: String,
        originLat: Double,
        originLng: Double
    ): List<HealthFacility> {
        val root = JSONObject(jsonString)
        val elements = root.optJSONArray("elements") ?: return emptyList()
        val rawPlaces = mutableListOf<RawOsmPlace>()

        for (i in 0 until elements.length()) {
            val el = elements.optJSONObject(i) ?: continue
            val tagsObj = el.optJSONObject("tags") ?: continue
            val lat = when {
                el.has("lat") -> el.optDouble("lat", Double.NaN)
                el.has("center") -> el.optJSONObject("center")?.optDouble("lat", Double.NaN) ?: Double.NaN
                else -> Double.NaN
            }
            val lng = when {
                el.has("lon") -> el.optDouble("lon", Double.NaN)
                el.has("center") -> el.optJSONObject("center")?.optDouble("lon", Double.NaN) ?: Double.NaN
                else -> Double.NaN
            }
            if (lat.isNaN() || lng.isNaN()) continue

            val tagMap = mutableMapOf<String, String>()
            val keys = tagsObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                tagMap[k] = tagsObj.optString(k)
            }
            rawPlaces.add(RawOsmPlace(el.optLong("id", i.toLong()), lat, lng, tagMap))
        }
        return buildFacilitiesFromRaw(rawPlaces, originLat, originLng)
    }

    internal fun buildFacilitiesFromRaw(
        rawPlaces: List<RawOsmPlace>,
        originLat: Double,
        originLng: Double
    ): List<HealthFacility> {
        val seenNames = mutableSetOf<String>()
        val results = mutableListOf<HealthFacility>()

        for (place in rawPlaces) {
            val tags = place.tags
            val amenity = tags["amenity"].orEmpty().lowercase()
            val healthcare = tags["healthcare"].orEmpty().lowercase()
            val rawName = tags["name"].orEmpty()
                .ifBlank { tags["name:en"].orEmpty() }
                .ifBlank { tags["name:hi"].orEmpty() }
                .ifBlank { tags["operator"].orEmpty() }
                .trim()
            if (rawName.isBlank()) continue

            val lat = place.latitude
            val lng = place.longitude
            val dedupKey = "${rawName.lowercase()}_${(lat * 1000).toInt()}_${(lng * 1000).toInt()}"
            if (!seenNames.add(dedupKey)) continue

            val typeLabel = when {
                amenity == "hospital" || healthcare == "hospital" -> "Hospital"
                amenity == "clinic" || healthcare == "clinic" || healthcare == "centre" -> "Clinic"
                amenity == "doctors" || healthcare == "doctor" -> "Doctor / Clinic"
                amenity == "pharmacy" || healthcare == "pharmacy" -> "Pharmacy"
                else -> "Health Center"
            }

            val street = tags["addr:street"].orEmpty()
            val suburb = tags["addr:suburb"].orEmpty().ifBlank { tags["addr:district"].orEmpty() }
            val city = tags["addr:city"].orEmpty().ifBlank { suburb }.ifBlank { "Nearby Area" }
            val fullAddr = tags["addr:full"].orEmpty().ifBlank {
                listOf(
                    tags["addr:housenumber"].orEmpty(),
                    street,
                    suburb,
                    tags["addr:city"].orEmpty(),
                    tags["addr:postcode"].orEmpty()
                ).filter { it.isNotBlank() }.joinToString(", ")
            }.ifBlank { "Near ${String.format(Locale.US, "%.4f, %.4f", lat, lng)}" }

            val phone = tags["phone"].orEmpty()
                .ifBlank { tags["contact:phone"].orEmpty() }
                .ifBlank { tags["contact:mobile"].orEmpty() }
                .ifBlank { tags["mobile"].orEmpty() }
                .ifBlank { tags["telephone"].orEmpty() }
                .ifBlank { tags["phone:mobile"].orEmpty() }
                .split(";", ",").first().trim()

            val hours = tags["opening_hours"].orEmpty()
            val open24x7 = hours.contains("24/7", ignoreCase = true) ||
                tags["emergency"].orEmpty().equals("yes", ignoreCase = true)

            results.add(
                HealthFacility(
                    id = "osm_${place.id}",
                    name = rawName,
                    type = typeLabel,
                    city = city,
                    address = fullAddr,
                    phone = phone,
                    latitude = lat,
                    longitude = lng,
                    open24x7 = open24x7,
                    sourceLabel = "OpenStreetMap"
                )
            )
        }

        return results.sortedBy {
            SafetyRuleEngine.haversineKm(originLat, originLng, it.latitude, it.longitude)
        }
    }
}
