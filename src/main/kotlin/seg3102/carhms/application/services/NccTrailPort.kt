package seg3102.carhms.application.services

import seg3102.carhms.domain.trail.valueobjects.DifficultyLevel
import seg3102.carhms.domain.trail.valueobjects.GeoCoordinates
import seg3102.carhms.domain.trail.valueobjects.OpeningSeason
import seg3102.carhms.domain.trail.valueobjects.SurfaceType

data class NccTrailRecord(
    val nccId: String,
    val name: String,
    val difficulty: DifficultyLevel,
    val surface: SurfaceType,
    val hikingAllowed: Boolean,
    val openingSeasons: List<OpeningSeason>,
    val coordinates: GeoCoordinates,
    val routePoints: List<GeoCoordinates>,
    val parkingDescription: String?,
    val sector: String,
    val trailType: String
)

interface NccTrailPort {
    fun fetchTrails(): List<NccTrailRecord>
}
