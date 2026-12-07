package seg3102.carhms.domain.identity.valueobjects

import seg3102.carhms.domain.common.DomainException

data class PasswordHash(
    val hash: String
) {
    init {
        if (hash.isBlank()) {
            throw DomainException("L'empreinte du mot de passe ne peut pas être vide.")
        }
    }
}
