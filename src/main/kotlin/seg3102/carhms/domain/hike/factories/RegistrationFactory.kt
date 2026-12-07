package seg3102.carhms.domain.hike.factories

import seg3102.carhms.domain.hike.entities.Registration
import seg3102.carhms.domain.hike.valueobjects.RegistrationStatus
import java.time.LocalDateTime
import java.util.UUID

interface RegistrationFactory {
    fun create(
        memberId: UUID,
        registeredAt: LocalDateTime,
        registrationOrder: Long,
        initialStatus: RegistrationStatus
    ): Registration
}
