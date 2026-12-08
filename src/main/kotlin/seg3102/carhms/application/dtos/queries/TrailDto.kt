package seg3102.carhms.application.dtos.queries

import seg3102.carhms.domain.trail.valueobjects.DifficultyLevel
import seg3102.carhms.domain.trail.valueobjects.SurfaceType
import java.util.UUID

data class TrailDto(
    val id: UUID,
    val nccId: String,
    val name: String,
    val difficulty: DifficultyLevel,
    val surface: SurfaceType,
    val hikingAllowed: Boolean,
    val openingSeasons: List<String>,
    val latitude: Double,
    val longitude: Double,
    val routePoints: List<GeoPointDto>,
    val parkingDescription: String?,
    val sector: String,
    val trailType: String
)
