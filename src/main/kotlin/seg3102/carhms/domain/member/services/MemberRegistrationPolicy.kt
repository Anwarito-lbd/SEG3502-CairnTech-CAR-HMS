package seg3102.carhms.domain.member.services

import seg3102.carhms.domain.common.DomainException
import seg3102.carhms.domain.member.valueobjects.LegalGuardian
import java.time.LocalDate
import java.time.Period

class MemberRegistrationPolicy {
    fun validate(
        birthDate: LocalDate,
        waiverAccepted: Boolean,
        legalGuardianName: String?,
        today: LocalDate
    ): LegalGuardian? {
        if (birthDate.isAfter(today)) {
            throw DomainException("La date de naissance ne peut pas être dans le futur.")
        }
        if (!waiverAccepted) {
            throw DomainException("L'acceptation de la décharge de responsabilité est obligatoire.")
        }
        val age = Period.between(birthDate, today).years
        if (age < 18) {
            if (legalGuardianName.isNullOrBlank()) {
                throw DomainException("Le nom d'un tuteur légal est obligatoire pour un membre mineur (moins de 18 ans).")
            }
            return LegalGuardian(legalGuardianName.trim())
        }
        return legalGuardianName?.takeIf { it.isNotBlank() }?.let { LegalGuardian(it.trim()) }
    }
}
