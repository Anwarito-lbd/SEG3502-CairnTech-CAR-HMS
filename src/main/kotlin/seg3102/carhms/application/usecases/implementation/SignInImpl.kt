package seg3102.carhms.application.usecases.implementation

import seg3102.carhms.application.dtos.queries.SignedInUserDto
import seg3102.carhms.application.services.PasswordHasher
import seg3102.carhms.application.usecases.SignIn
import seg3102.carhms.domain.common.DomainException
import seg3102.carhms.domain.identity.facade.IdentityFacade
import seg3102.carhms.domain.identity.valueobjects.Role
import java.util.UUID

class SignInImpl(
    private val identityFacade: IdentityFacade,
    private val passwordHasher: PasswordHasher
) : SignIn {
    override fun authenticate(email: String, password: String): SignedInUserDto {
        val account = identityFacade.findAccountByEmail(email.trim())
        // Même message dans tous les cas pour ne pas révéler quels courriels possèdent un compte
        if (account == null || !account.active || !passwordHasher.matches(password, account.passwordHash.hash)) {
            throw DomainException("Courriel ou mot de passe incorrect.")
        }
        return SignedInUserDto(
            memberId = account.memberId,
            email = account.email,
            roles = account.roles
        )
    }

    override fun currentRoles(memberId: UUID): Set<Role>? {
        val account = identityFacade.findAccountByMemberId(memberId) ?: return null
        return if (account.active) account.roles else null
    }
}
