package org.com.network

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.encodeURLParameter
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.com.ui.components.calculateDistanceKm
import kotlin.math.max
import kotlin.math.roundToInt

enum class DirectionTravelMode {
    BEST,
    DRIVING,
    TRANSIT,
    WALKING
}

data class RouteLatLng(
    val latitude: Double,
    val longitude: Double
)

data class RoadRouteStep(
    val instruction: String,
    val distanceText: String
)

data class RoadRouteOption(
    val summary: String,
    val subtitle: String,
    val isFastest: Boolean,
    val distanceKm: Double,
    val distanceText: String,
    val durationMinutes: Int,
    val durationText: String,
    val points: List<RouteLatLng>,
    val steps: List<RoadRouteStep>
)

object RoadDirectionsService {

    private val json = Json { ignoreUnknownKeys = true }
    private val httpClient by lazy { HttpClient() }

    fun formatDuration(minutes: Int): String {
        val m = max(1, minutes)
        if (m < 60) return "$m min"
        val h = m / 60
        val rem = m % 60
        return if (rem > 0) "$h hr $rem min" else "$h hr"
    }

    fun formatCompactTabDuration(minutes: Int): String {
        val m = max(1, minutes)
        if (m < 60) return "$m min"
        val h = m / 60
        val rem = m % 60
        return if (rem >= 15) "$h hr ${rem}m" else "$h hr"
    }

    fun formatDistance(km: Double): String {
        if (km <= 0.0) return "0 m"
        if (km < 1.0) return "${max(1, (km * 1000.0).roundToInt())} m"
        val rounded = (km * 10.0).roundToInt() / 10.0
        return "$rounded km"
    }

    fun parseOsrmRoutesJson(jsonText: String): List<RoadRouteOption> {
        val root = runCatching { json.parseToJsonElement(jsonText).jsonObject }.getOrNull() ?: return emptyList()
        val code = root["code"]?.jsonPrimitive?.content ?: ""
        if (!code.equals("Ok", ignoreCase = true)) return emptyList()

        val routesArr = root["routes"]?.jsonArray ?: return emptyList()
        return routesArr.mapIndexedNotNull { idx, elem ->
            val routeObj = elem.jsonObject
            val coordsArr = routeObj["geometry"]?.jsonObject?.get("coordinates")?.jsonArray ?: return@mapIndexedNotNull null
            val points = coordsArr.mapNotNull { coordElem ->
                val pair = coordElem.jsonArray
                if (pair.size >= 2) {
                    val lng = pair[0].jsonPrimitive.doubleOrNull
                    val lat = pair[1].jsonPrimitive.doubleOrNull
                    if (lat != null && lng != null) RouteLatLng(lat, lng) else null
                } else null
            }
            if (points.size < 2) return@mapIndexedNotNull null

            val distKm = (routeObj["distance"]?.jsonPrimitive?.doubleOrNull ?: 0.0) / 1000.0
            val durMins = max(1, ((routeObj["duration"]?.jsonPrimitive?.doubleOrNull ?: 0.0) / 60.0).roundToInt())

            val roadNames = mutableListOf<String>()
            val steps = mutableListOf<RoadRouteStep>()

            val legs = routeObj["legs"]?.jsonArray
            val firstLeg = legs?.firstOrNull()?.jsonObject
            val stepsArr = firstLeg?.get("steps")?.jsonArray
            stepsArr?.forEach { stepElem ->
                val stepObj = stepElem.jsonObject
                val name = stepObj["name"]?.jsonPrimitive?.content?.trim().orEmpty()
                if (name.isNotBlank() && !name.equals("unnamed road", ignoreCase = true) && !roadNames.contains(name)) {
                    roadNames.add(name)
                }
                val maneuver = stepObj["maneuver"]?.jsonObject
                val mType = maneuver?.get("type")?.jsonPrimitive?.content ?: "Continue"
                val mMod = maneuver?.get("modifier")?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }?.let { " $it" } ?: ""
                val stepDistMeters = stepObj["distance"]?.jsonPrimitive?.doubleOrNull ?: 0.0
                val stepDistText = if (stepDistMeters > 0) {
                    if (stepDistMeters < 1000.0) "${stepDistMeters.roundToInt()} m"
                    else "${((stepDistMeters / 100.0).roundToInt() / 10.0)} km"
                } else ""

                if (!mType.equals("arrive", ignoreCase = true)) {
                    val niceType = mType.replaceFirstChar { it.uppercase() }
                    val instruction = buildString {
                        append(niceType)
                        append(mMod)
                        if (name.isNotBlank()) append(" onto $name")
                    }
                    steps.add(RoadRouteStep(instruction = instruction, distanceText = stepDistText))
                }
            }

            val summaryName = if (roadNames.isNotEmpty()) "via ${roadNames.first()}" else "Route ${idx + 1}"
            RoadRouteOption(
                summary = summaryName,
                subtitle = if (idx == 0) "Fastest route, usual traffic" else "Alternative route",
                isFastest = idx == 0,
                distanceKm = distKm,
                distanceText = formatDistance(distKm),
                durationMinutes = durMins,
                durationText = formatDuration(durMins),
                points = points,
                steps = steps
            )
        }
    }

    fun buildFallbackDirectRoute(
        originLat: Double,
        originLng: Double,
        destLat: Double,
        destLng: Double,
        mode: DirectionTravelMode
    ): RoadRouteOption {
        val straightKm = calculateDistanceKm(originLat, originLng, destLat, destLng)
        val roadKm = straightKm * 1.28
        val speedKmH = if (mode == DirectionTravelMode.WALKING) 4.8 else 28.0
        val durMins = max(1, ((roadKm / speedKmH) * 60.0).roundToInt())
        return RoadRouteOption(
            summary = "Direct route",
            subtitle = "Estimated route",
            isFastest = true,
            distanceKm = roadKm,
            distanceText = formatDistance(roadKm),
            durationMinutes = durMins,
            durationText = formatDuration(durMins),
            points = listOf(RouteLatLng(originLat, originLng), RouteLatLng(destLat, destLng)),
            steps = emptyList()
        )
    }

    suspend fun fetchRoutes(
        originLat: Double,
        originLng: Double,
        destLat: Double,
        destLng: Double,
        mode: DirectionTravelMode
    ): List<RoadRouteOption> {
        if (mode == DirectionTravelMode.TRANSIT) {
            return emptyList()
        }
        val profile = if (mode == DirectionTravelMode.WALKING) "foot" else "driving"
        val url = "https://router.project-osrm.org/route/v1/$profile/$originLng,$originLat;$destLng,$destLat?alternatives=true&overview=full&geometries=geojson&steps=true"
        return safeApiCatching(onError = { emptyList() }) {
            val responseText = httpClient.get(url).bodyAsText()
            parseOsrmRoutesJson(responseText)
        }
    }

    suspend fun geocodePlaceTanzania(query: String): Pair<Double, Double>? {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return null
        val url = "https://nominatim.openstreetmap.org/search?format=jsonv2&limit=1&q=${("$trimmed, Tanzania").encodeURLParameter()}"
        return safeApiCatching(onError = { null }) {
            val body = httpClient.get(url) {
                header("Accept", "application/json")
                header("User-Agent", "RoomifyApp/1.0")
            }.bodyAsText()
            val arr = json.parseToJsonElement(body).jsonArray
            val first = arr.firstOrNull()?.jsonObject ?: return@safeApiCatching null
            val lat = first["lat"]?.jsonPrimitive?.doubleOrNull ?: return@safeApiCatching null
            val lng = first["lon"]?.jsonPrimitive?.doubleOrNull ?: return@safeApiCatching null
            lat to lng
        }
    }
}
