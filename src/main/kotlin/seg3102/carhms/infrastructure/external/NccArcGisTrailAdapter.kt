package seg3102.carhms.infrastructure.external

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.core.io.ClassPathResource
import org.springframework.stereotype.Component
import seg3102.carhms.application.services.NccTrailPort
import seg3102.carhms.application.services.NccTrailRecord
import seg3102.carhms.domain.trail.valueobjects.DifficultyLevel
import seg3102.carhms.domain.trail.valueobjects.GeoCoordinates
import seg3102.carhms.domain.trail.valueobjects.OpeningSeason
import seg3102.carhms.domain.trail.valueobjects.SurfaceType
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

/**
 * Adaptateur externe des sentiers de la Commission de la capitale nationale (CCN).
 * Tente d'interroger le jeu de données ouvert ArcGIS de la CCN (CAR-Req-01) et bascule
 * automatiquement sur la réplique locale certifiée en cas d'indisponibilité du service externe.
 */
@Component
class NccArcGisTrailAdapter(
    private val objectMapper: ObjectMapper,
    @Value("\${carhms.ncc.sync-enabled:false}")
    private val liveSyncEnabled: Boolean,
    @Value("\${carhms.ncc.api-url:https://services2.arcgis.com/WLyMuZUO221b5u5H/arcgis/rest/services/NCC_Trails/FeatureServer/0/query?where=1%3D1&outFields=*&outSR=4326&f=geojson&resultRecordCount=15}")
    private val nccApiUrl: String,
    @Value("\${carhms.ncc.timeout-ms:4000}")
    private val timeoutMs: Long
) : NccTrailPort {

    private val logger = LoggerFactory.getLogger(NccArcGisTrailAdapter::class.java)
    private val httpClient: HttpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofMillis(timeoutMs))
        .build()

    override fun fetchTrails(): List<NccTrailRecord> {
        val localCatalog = loadBundledNccCatalog()
        if (!liveSyncEnabled) {
            return localCatalog
        }
        return try {
            val liveTrails = fetchLiveFromArcGis()
            if (liveTrails.isNotEmpty()) {
                logger.info("Synchronisation CCN ArcGIS réussie ({} sentiers récupérés + catalogue local).", liveTrails.size)
                val merged = LinkedHashMap<String, NccTrailRecord>()
                localCatalog.forEach { merged[it.nccId] = it }
                liveTrails.forEach { merged.putIfAbsent(it.nccId, it) }
                merged.values.toList()
            } else {
                localCatalog
            }
        } catch (ex: Exception) {
            logger.warn("API ArcGIS de la CCN indisponible ({}) — utilisation du cache local CCN.", ex.message)
            localCatalog
        }
    }

    private fun fetchLiveFromArcGis(): List<NccTrailRecord> {
        val req = HttpRequest.newBuilder()
            .uri(URI.create(nccApiUrl))
            .timeout(Duration.ofMillis(timeoutMs))
            .GET()
            .build()
        val resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString())
        if (resp.statusCode() !in 200..299) {
            return emptyList()
        }
        val root = objectMapper.readTree(resp.body())
        val features = root.path("features")
        if (!features.isArray) return emptyList()

        val result = mutableListOf<NccTrailRecord>()
        for (feat in features) {
            val props = feat.path("properties")
            val name = props.path("NAME_FR").asText("").ifBlank {
                props.path("NAME_EN").asText("").ifBlank { props.path("TRAIL_NAME").asText("") }
            }
            if (name.isBlank()) continue
            val oid = props.path("OBJECTID").asText("").ifBlank { props.path("FID").asText("") }
            val nccId = "NCC-LIVE-${oid.ifBlank { name.hashCode().toString() }}"
            val route = extractGeoJsonLine(feat.path("geometry"))
            val start = route.firstOrNull() ?: GeoCoordinates(45.4892, -75.8621)
            result.add(
                NccTrailRecord(
                    nccId = nccId,
                    name = name,
                    difficulty = parseDifficulty(props.path("DIFFICULTY").asText("INTERMEDIATE")),
                    surface = parseSurface(props.path("SURFACE").asText("NATURAL")),
                    hikingAllowed = true,
                    openingSeasons = listOf(OpeningSeason.ALL_YEAR),
                    coordinates = start,
                    routePoints = route.ifEmpty { listOf(start) },
                    parkingDescription = props.path("PARKING").asText(null),
                    sector = props.path("SECTOR").asText("Région de la capitale nationale").ifBlank { "Région de la capitale nationale" },
                    trailType = props.path("TYPE").asText("Sentier CCN").ifBlank { "Sentier CCN" }
                )
            )
        }
        return result
    }

    private fun extractGeoJsonLine(geometry: JsonNode): List<GeoCoordinates> {
        val type = geometry.path("type").asText("")
        val coords = geometry.path("coordinates")
        if (!coords.isArray) return emptyList()
        val lineNode = when (type) {
            "LineString" -> coords
            "MultiLineString" -> coords.firstOrNull() ?: return emptyList()
            else -> return emptyList()
        }
        val points = mutableListOf<GeoCoordinates>()
        for (pt in lineNode) {
            if (pt.isArray && pt.size() >= 2) {
                val lon = pt[0].asDouble()
                val lat = pt[1].asDouble()
                if (lat in -90.0..90.0 && lon in -180.0..180.0) {
                    points.add(GeoCoordinates(lat, lon))
                }
            }
        }
        return points.take(60)
    }

    private fun loadBundledNccCatalog(): List<NccTrailRecord> {
        val res = ClassPathResource("data/ncc-trails-seed.json")
        val root = objectMapper.readTree(res.inputStream)
        return root.map { node ->
            val coordNode = node.path("coordinates")
            val start = GeoCoordinates(coordNode[0].asDouble(), coordNode[1].asDouble())
            val route = node.path("routePoints").map { GeoCoordinates(it[0].asDouble(), it[1].asDouble()) }
            val season = when (node.path("season").asText("ALL_YEAR").uppercase()) {
                "SUMMER" -> listOf(OpeningSeason.SUMMER)
                "WINTER" -> listOf(OpeningSeason.WINTER)
                else -> listOf(OpeningSeason.ALL_YEAR)
            }
            NccTrailRecord(
                nccId = node.path("nccId").asText(),
                name = node.path("name").asText(),
                difficulty = DifficultyLevel.valueOf(node.path("difficulty").asText("BEGINNER")),
                surface = SurfaceType.valueOf(node.path("surface").asText("NATURAL")),
                hikingAllowed = node.path("hikingAllowed").asBoolean(true),
                openingSeasons = season,
                coordinates = start,
                routePoints = route.ifEmpty { listOf(start) },
                parkingDescription = node.path("parkingDescription").asText(null),
                sector = node.path("sector").asText("Parc de la Gatineau"),
                trailType = node.path("trailType").asText("Sentier")
            )
        }
    }

    private fun parseDifficulty(raw: String): DifficultyLevel = when {
        raw.contains("EXPERT", true) || raw.contains("VERY", true) || raw.contains("TRÈS", true) -> DifficultyLevel.EXPERT
        raw.contains("ADV", true) || raw.contains("DIFFICILE", true) || raw.contains("HARD", true) -> DifficultyLevel.ADVANCED
        raw.contains("INTER", true) || raw.contains("MOD", true) -> DifficultyLevel.INTERMEDIATE
        else -> DifficultyLevel.BEGINNER
    }

    private fun parseSurface(raw: String): SurfaceType = when {
        raw.contains("PAV", true) || raw.contains("ASPH", true) -> SurfaceType.PAVED
        raw.contains("GRAV", true) || raw.contains("STONE", true) -> SurfaceType.GRAVEL
        raw.contains("MIX", true) -> SurfaceType.MIXED
        raw.contains("NAT", true) || raw.contains("DIRT", true) -> SurfaceType.NATURAL
        else -> SurfaceType.UNKNOWN
    }
}
