package seg3102.carhms.domain.hike.valueobjects

import seg3102.carhms.domain.common.DomainException

data class Capacity(
    val maximumParticipants: Int
) {
    init {
        if (maximumParticipants <= 0) {
            throw DomainException("La capacité maximale de la randonnée doit être strictement positive.")
        }
    }
}
