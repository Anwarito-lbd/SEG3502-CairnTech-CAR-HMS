package seg3102.carhms.domain.identity.entities

import seg3102.carhms.domain.common.DomainException
import seg3102.carhms.domain.identity.valueobjects.PasswordHash
import seg3102.carhms.domain.identity.valueobjects.Role
import java.util.UUID

class Account(
    val id: UUID,
    val memberId: UUID,
    val email: String,
    val passwordHash: PasswordHash,
    active: Boolean = true,
    initialRoles: Set<Role> = setOf(Role.HIKER)
) {
    var active: Boolean = active
        private set

    private val _roles: MutableSet<Role> = initialRoles.toMutableSet()
    val roles: Set<Role> get() = _roles.toSet()

    init {
        if (email.isBlank() || !email.contains("@")) {
            throw DomainException("L'adresse courriel du compte est invalide.")
        }
        if (_roles.isEmpty()) {
            throw DomainException("Un compte utilisateur doit posséder au moins un rôle.")
        }
    }

    fun activate() {
        active = true
    }

    fun assignRole(role: Role) {
        _roles.add(role)
    }

    fun hasRole(role: Role): Boolean = _roles.contains(role)
}
