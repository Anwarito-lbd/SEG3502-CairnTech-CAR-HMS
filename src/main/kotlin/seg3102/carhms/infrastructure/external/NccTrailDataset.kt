package seg3102.carhms.infrastructure.external

import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.stereotype.Component
import seg3102.carhms.application.services.TrailRouteCatalog
import seg3102.carhms.domain.trail.valueobjects.DifficultyLevel
import seg3102.carhms.domain.trail.valueobjects.GeoCoordinates
import seg3102.carhms.domain.trail.valueobjects.OpeningSeason
import seg3102.carhms.domain.trail.valueobjects.SurfaceType

/**
 * Réplique locale de sentiers du parc de la Gatineau extraite de la couche publique
 * « Paths and Trails » de la Commission de la capitale nationale (CCN).
 *
 * Source : https://services2.arcgis.com/WLyMuW006nKOfa5Z/arcgis/rest/services/NCC_Paths_and_Trails/FeatureServer/1
 * Jeu commité : classpath:ncc/gatineau-trails.geojson (géométries simplifiées, WGS84, relevé le 2026-12-06).
 */
@Component
class NccTrailDataset(mapper: ObjectMapper) {
    val trails: List<NccTrail> = load(mapper)

    private fun load(mapper: ObjectMapper): List<NccTrail> {
        val stream = javaClass.classLoader.getResourceAsStream(RESOURCE)
            ?: error("Jeu de sentiers CCN introuvable : $RESOURCE")
        val root = stream.use { mapper.readTree(it) }
        return root.path("features").mapNotNull { feature ->
            val props = feature.path("properties")
            val official = props.path("nccNameFr").asText("").trim()
            val id = IDENTIFIERS[official] ?: return@mapNotNull null
            val route = feature.path("geometry").path("coordinates")
                .filter { it.size() >= 2 }
                .map { GeoCoordinates(latitude = it.get(1).asDouble(), longitude = it.get(0).asDouble()) }
            if (route.isEmpty()) return@mapNotNull null
            NccTrail(
                nccId = id,
                name = DISPLAY_NAMES[official] ?: official,
                difficulty = difficulty(props.path("difficulty").asText("")),
                seasons = seasons(props.path("season").asText("")),
                surface = surface(props.path("surface").asText("")),
                hasParking = props.path("parking").asText("").equals("Y", ignoreCase = true),
                hikingAllowed = !props.path("hiking").asText("Y").equals("N", ignoreCase = true),
                route = route
            )
        }
    }

    private fun difficulty(raw: String): DifficultyLevel = when (raw.substringBefore(" /").trim().lowercase()) {
        "easy" -> DifficultyLevel.BEGINNER
        "difficult" -> DifficultyLevel.ADVANCED
        "most difficult" -> DifficultyLevel.EXPERT
        else -> DifficultyLevel.INTERMEDIATE
    }

    private fun seasons(raw: String): List<OpeningSeason> = when {
        raw.contains("Year", ignoreCase = true) -> listOf(OpeningSeason.ALL_YEAR)
        raw.contains("Winter", ignoreCase = true) -> listOf(OpeningSeason.WINTER)
        raw.contains("Summer", ignoreCase = true) -> listOf(OpeningSeason.SUMMER)
        else -> listOf(OpeningSeason.ALL_YEAR)
    }

    private fun surface(raw: String): SurfaceType = when {
        raw.contains("Gravel", ignoreCase = true) || raw.contains("Stonedust", ignoreCase = true) -> SurfaceType.GRAVEL
        raw.contains("Asphalt", ignoreCase = true) ||
            raw.contains("Chipseal", ignoreCase = true) ||
            raw.contains("Concrete", ignoreCase = true) -> SurfaceType.PAVED
        raw.contains("Soil", ignoreCase = true) || raw.contains("Dirt", ignoreCase = true) -> SurfaceType.NATURAL
        raw.isBlank() -> SurfaceType.UNKNOWN
        else -> SurfaceType.MIXED
    }

    companion object {
        const val RESOURCE = "ncc/gatineau-trails.geojson"

        private val IDENTIFIERS = mapOf(
            "Des Loups" to "ncc-des-loups",
            "Mont King" to "ncc-mont-king",
            "Lac Pink" to "ncc-lac-pink",
            "La chute de Luskville" to "ncc-chute-luskville",
            "Sentier de la caverne Lusk" to "ncc-caverne-lusk",
            "Belvédère Champlain" to "ncc-belvedere-champlain",
            "Sentier du Ruisseau-Leamy" to "ncc-ruisseau-leamy",
            "Lauriault" to "ncc-lauriault"
        )

        private val DISPLAY_NAMES = mapOf(
            "Des Loups" to "Sentier des Loups",
            "Mont King" to "Sentier du Mont King",
            "Lac Pink" to "Sentier du Lac Pink",
            "Lauriault" to "Sentier Lauriault"
        )
    }
}

class NccTrail(
    val nccId: String,
    val name: String,
    val difficulty: DifficultyLevel,
    val seasons: List<OpeningSeason>,
    val surface: SurfaceType,
    val hasParking: Boolean,
    val hikingAllowed: Boolean,
    val route: List<GeoCoordinates>
) {
    val start: GeoCoordinates get() = route.first()
}

/** Implémente le service applicatif TrailRouteCatalog à partir de la réplique CCN. */
@Component
class NccTrailRouteCatalog(private val dataset: NccTrailDataset) : TrailRouteCatalog {
    override fun routeOf(nccId: String): List<GeoCoordinates> =
        dataset.trails.firstOrNull { it.nccId == nccId }?.route ?: emptyList()
}
