package seg3102.carhms.domain.member.valueobjects

import seg3102.carhms.domain.common.DomainException

data class EmergencyContact(
    val name: String,
    val phone: String
) {
    init {
        if (name.isBlank()) {
            throw DomainException("Le nom du contact d'urgence est obligatoire.")
        }
        if (phone.isBlank()) {
            throw DomainException("Le numéro de téléphone du contact d'urgence est obligatoire.")
        }
    }
}
