package seg3102.carhms.application.dtos.queries

import seg3102.carhms.domain.trail.valueobjects.DifficultyLevel
import seg3102.carhms.domain.trail.valueobjects.SurfaceType

data class TrailViewDto(
    val id: String,
    val name: String,
    val difficulty: DifficultyLevel,
    val season: String,
    val surface: SurfaceType,
    val hasParking: Boolean,
    val hikingAllowed: Boolean,
    val startLatitude: Double,
    val startLongitude: Double,
    val route: List<GeoPointDto>
)
