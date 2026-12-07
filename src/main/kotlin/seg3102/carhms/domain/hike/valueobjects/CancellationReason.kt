package seg3102.carhms.domain.hike.valueobjects

import seg3102.carhms.domain.common.DomainException

data class CancellationReason(
    val description: String
) {
    init {
        if (description.isBlank()) {
            throw DomainException("Un motif d'annulation est obligatoire.")
        }
    }
}
