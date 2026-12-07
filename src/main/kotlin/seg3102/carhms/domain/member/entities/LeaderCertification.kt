package seg3102.carhms.domain.member.entities

import seg3102.carhms.domain.common.DomainException
import seg3102.carhms.domain.member.valueobjects.SkillLevel
import java.time.LocalDate
import java.util.UUID

class LeaderCertification(
    val certificationNumber: String,
    val issuedAt: LocalDate,
    val expiresAt: LocalDate,
    val maximumLevel: SkillLevel,
    val approvedBy: UUID? = null
) {
    init {
        if (certificationNumber.isBlank()) {
            throw DomainException("Le numéro de certification est obligatoire.")
        }
        if (!expiresAt.isAfter(issuedAt)) {
            throw DomainException("La date d'expiration de la certification doit être postérieure à la date de délivrance.")
        }
    }

    fun isValidOn(date: LocalDate): Boolean =
        !date.isBefore(issuedAt) && !date.isAfter(expiresAt)
}
