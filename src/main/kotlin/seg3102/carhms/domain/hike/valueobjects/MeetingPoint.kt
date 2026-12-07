package seg3102.carhms.domain.hike.valueobjects

import seg3102.carhms.domain.common.DomainException

data class MeetingPoint(
    val latitude: Double,
    val longitude: Double
) {
    init {
        if (latitude !in -90.0..90.0) {
            throw DomainException("La latitude du point de rassemblement doit être comprise entre -90 et 90.")
        }
        if (longitude !in -180.0..180.0) {
            throw DomainException("La longitude du point de rassemblement doit être comprise entre -180 et 180.")
        }
    }
}
