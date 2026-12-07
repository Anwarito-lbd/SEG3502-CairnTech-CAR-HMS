package seg3102.carhms.domain.trail.valueobjects

import seg3102.carhms.domain.common.DomainException

data class ParkingInformation(
    val description: String
) {
    init {
        if (description.isBlank()) {
            throw DomainException("La description du stationnement ne peut pas être vide.")
        }
    }
}
