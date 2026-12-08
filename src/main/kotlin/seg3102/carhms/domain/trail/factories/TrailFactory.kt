package seg3102.carhms.domain.trail.factories

import seg3102.carhms.domain.trail.entities.Trail
import seg3102.carhms.domain.trail.valueobjects.DifficultyLevel
import seg3102.carhms.domain.trail.valueobjects.GeoCoordinates
import seg3102.carhms.domain.trail.valueobjects.OpeningSeason
import seg3102.carhms.domain.trail.valueobjects.ParkingInformation
import seg3102.carhms.domain.trail.valueobjects.SurfaceType

interface TrailFactory {
    fun create(
        nccId: String,
        name: String,
        difficulty: DifficultyLevel,
        surface: SurfaceType,
        hikingAllowed: Boolean,
        openingSeasons: List<OpeningSeason>,
        coordinates: GeoCoordinates,
        parkingInformation: ParkingInformation? = null,
        routePoints: List<GeoCoordinates> = emptyList(),
        sector: String = "Parc de la Gatineau",
        trailType: String = "Sentier"
    ): Trail
}
