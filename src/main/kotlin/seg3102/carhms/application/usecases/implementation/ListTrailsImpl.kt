package seg3102.carhms.application.usecases.implementation

import seg3102.carhms.application.dtos.queries.GeoPointDto
import seg3102.carhms.application.dtos.queries.TrailViewDto
import seg3102.carhms.application.services.TrailRouteCatalog
import seg3102.carhms.application.usecases.ListTrails
import seg3102.carhms.domain.trail.facade.TrailFacade
import seg3102.carhms.domain.trail.valueobjects.OpeningSeason

class ListTrailsImpl(
    private val trailFacade: TrailFacade,
    private val trailRouteCatalog: TrailRouteCatalog
) : ListTrails {
    override fun listTrails(): List<TrailViewDto> =
        trailFacade.listTrails()
            .sortedBy { it.name }
            .map { trail ->
                TrailViewDto(
                    id = trail.nccId,
                    name = trail.name,
                    difficulty = trail.difficulty,
                    season = seasonLabel(trail.openingSeasons),
                    surface = trail.surface,
                    hasParking = trail.parkingInformation != null,
                    hikingAllowed = trail.hikingAllowed,
                    startLatitude = trail.coordinates.latitude,
                    startLongitude = trail.coordinates.longitude,
                    route = trailRouteCatalog.routeOf(trail.nccId).map { GeoPointDto(it.latitude, it.longitude) }
                )
            }

    private fun seasonLabel(seasons: List<OpeningSeason>): String = when {
        seasons.contains(OpeningSeason.ALL_YEAR) -> "ALL_YEAR"
        seasons == listOf(OpeningSeason.SUMMER) -> "SUMMER"
        seasons == listOf(OpeningSeason.WINTER) -> "WINTER"
        else -> "CUSTOM"
    }
}
