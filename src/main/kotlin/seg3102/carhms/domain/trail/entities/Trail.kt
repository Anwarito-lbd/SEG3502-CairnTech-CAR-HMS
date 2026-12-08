package seg3102.carhms.domain.trail.entities

import seg3102.carhms.domain.common.DomainException
import seg3102.carhms.domain.trail.valueobjects.DifficultyLevel
import seg3102.carhms.domain.trail.valueobjects.GeoCoordinates
import seg3102.carhms.domain.trail.valueobjects.OpeningSeason
import seg3102.carhms.domain.trail.valueobjects.ParkingInformation
import seg3102.carhms.domain.trail.valueobjects.SurfaceType
import java.time.LocalDate
import java.util.UUID

class Trail(
    val id: UUID,
    val nccId: String,
    val name: String,
    val difficulty: DifficultyLevel,
    val surface: SurfaceType,
    val hikingAllowed: Boolean,
    val openingSeasons: List<OpeningSeason>,
    val coordinates: GeoCoordinates,
    val parkingInformation: ParkingInformation? = null,
    val routePoints: List<GeoCoordinates> = emptyList(),
    val sector: String = "Parc de la Gatineau",
    val trailType: String = "Sentier"
) {
    init {
        if (nccId.isBlank()) {
            throw DomainException("L'identifiant CCN du sentier est obligatoire.")
        }
        if (name.isBlank()) {
            throw DomainException("Le nom du sentier est obligatoire.")
        }
        if (openingSeasons.isEmpty()) {
            throw DomainException("Un sentier doit posséder au moins une saison d'ouverture.")
        }
    }

    fun isOpenOn(date: LocalDate): Boolean =
        hikingAllowed && openingSeasons.any { it.contains(date) }
}
