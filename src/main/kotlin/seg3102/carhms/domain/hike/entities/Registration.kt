package seg3102.carhms.domain.hike.entities

import seg3102.carhms.domain.common.DomainException
import seg3102.carhms.domain.hike.valueobjects.RegistrationStatus
import java.time.LocalDateTime
import java.util.UUID

class Registration(
    val id: UUID,
    val memberId: UUID,
    val registeredAt: LocalDateTime,
    val registrationOrder: Long,
    status: RegistrationStatus
) {
    var status: RegistrationStatus = status
        private set

    fun confirm() {
        if (status != RegistrationStatus.WAITLISTED && status != RegistrationStatus.CONFIRMED) {
            throw DomainException("Seule une inscription en liste d'attente peut être confirmée.")
        }
        status = RegistrationStatus.CONFIRMED
    }

    fun cancel() {
        if (status == RegistrationStatus.WAITLIST_EXPIRED) {
            throw DomainException("Une inscription expirée ne peut pas être annulée (H06).")
        }
        status = RegistrationStatus.CANCELLED
    }

    fun expire() {
        if (status != RegistrationStatus.WAITLISTED) {
            throw DomainException("Seule une inscription en liste d'attente peut expirer.")
        }
        status = RegistrationStatus.WAITLIST_EXPIRED
    }

    fun isActive(): Boolean =
        status == RegistrationStatus.CONFIRMED || status == RegistrationStatus.WAITLISTED
}
