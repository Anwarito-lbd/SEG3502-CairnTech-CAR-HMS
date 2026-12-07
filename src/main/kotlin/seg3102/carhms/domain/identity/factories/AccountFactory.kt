package seg3102.carhms.domain.identity.factories

import seg3102.carhms.domain.identity.entities.Account
import seg3102.carhms.domain.identity.valueobjects.PasswordHash
import seg3102.carhms.domain.identity.valueobjects.Role
import java.util.UUID

interface AccountFactory {
    fun create(
        memberId: UUID,
        email: String,
        passwordHash: PasswordHash,
        roles: Set<Role> = setOf(Role.HIKER)
    ): Account
}
