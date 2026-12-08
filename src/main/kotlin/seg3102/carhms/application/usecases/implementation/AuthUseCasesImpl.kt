package seg3102.carhms.application.usecases.implementation

import seg3102.carhms.application.dtos.queries.AuthSessionDto
import seg3102.carhms.application.dtos.queries.SignInDto
import seg3102.carhms.application.dtos.queries.SignOutDto
import seg3102.carhms.application.services.PasswordHasher
import seg3102.carhms.application.services.TokenService
import seg3102.carhms.application.usecases.SignIn
import seg3102.carhms.application.usecases.SignOut
import seg3102.carhms.domain.common.DomainException
import seg3102.carhms.domain.identity.facade.IdentityFacade
import seg3102.carhms.domain.member.facade.MemberFacade
import java.time.Clock
import java.time.LocalDate
import java.util.UUID

class SignInImpl(
    private val identityFacade: IdentityFacade,
    private val memberFacade: MemberFacade,
    private val passwordHasher: PasswordHasher,
    private val tokenService: TokenService,
    private val clock: Clock
) : SignIn {

    override fun signIn(command: SignInDto): AuthSessionDto {
        val email = command.email.trim()
        if (email.isBlank() || command.password.isBlank()) {
            throw DomainException("Le courriel et le mot de passe sont obligatoires.")
        }
        val account = identityFacade.findAccountByEmail(email)
            ?: throw DomainException("Identifiants invalides : courriel ou mot de passe incorrect.")
        if (!account.active) {
            throw DomainException("Ce compte utilisateur est désactivé.")
        }
        if (!passwordHasher.matches(command.password, account.passwordHash.hash)) {
            throw DomainException("Identifiants invalides : courriel ou mot de passe incorrect.")
        }
        val token = tokenService.issueToken(account)
        return buildSession(account.memberId, account.id, account.email, account.roles, token)
    }

    override fun getSession(memberId: UUID, currentToken: String): AuthSessionDto {
        val account = identityFacade.findAccountByMemberId(memberId)
            ?: throw DomainException("Session invalide : compte introuvable.")
        if (!account.active) {
            throw DomainException("Ce compte utilisateur est désactivé.")
        }
        return buildSession(account.memberId, account.id, account.email, account.roles, currentToken)
    }

    private fun buildSession(
        memberId: UUID,
        accountId: UUID,
        email: String,
        roles: Set<seg3102.carhms.domain.identity.valueobjects.Role>,
        token: String
    ): AuthSessionDto {
        val member = memberFacade.findMember(memberId)
        val today = LocalDate.now(clock)
        val cert = member.leaderCertification
        val validLeader = cert != null && cert.isValidOn(today)
        return AuthSessionDto(
            token = token,
            accountId = accountId,
            memberId = member.id,
            email = email,
            fullName = member.fullName(),
            roles = roles,
            skillLevel = member.skillLevel,
            membershipStatus = member.status,
            certifiedLeader = validLeader,
            maxOrganizerLevel = if (validLeader) cert?.maximumLevel else null
        )
    }
}

class SignOutImpl(
    private val tokenService: TokenService
) : SignOut {
    override fun signOut(command: SignOutDto): Boolean {
        if (command.token.isNotBlank()) {
            tokenService.revokeToken(command.token)
        }
        return true
    }
}
