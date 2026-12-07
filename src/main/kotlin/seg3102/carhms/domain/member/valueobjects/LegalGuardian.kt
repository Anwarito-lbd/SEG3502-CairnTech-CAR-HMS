package seg3102.carhms.domain.member.valueobjects

import seg3102.carhms.domain.common.DomainException

data class LegalGuardian(
    val name: String
) {
    init {
        if (name.isBlank()) {
            throw DomainException("Le nom du tuteur légal ne peut pas être vide.")
        }
    }
}
