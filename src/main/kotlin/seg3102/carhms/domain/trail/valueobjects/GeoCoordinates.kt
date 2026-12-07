package seg3102.carhms.domain.trail.valueobjects

import seg3102.carhms.domain.common.DomainException

data class GeoCoordinates(
    val latitude: Double,
    val longitude: Double
) {
    init {
        if (latitude !in -90.0..90.0) {
            throw DomainException("La latitude doit être comprise entre -90 et 90.")
        }
        if (longitude !in -180.0..180.0) {
            throw DomainException("La longitude doit être comprise entre -180 et 180.")
        }
    }
}
