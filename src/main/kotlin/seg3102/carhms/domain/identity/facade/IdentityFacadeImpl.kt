package seg3102.carhms.domain.identity.facade

import seg3102.carhms.application.services.DomainEventPublisher
import seg3102.carhms.domain.common.DomainException
import seg3102.carhms.domain.identity.entities.Account
import seg3102.carhms.domain.identity.entities.InvitationCode
import seg3102.carhms.domain.identity.events.AccountOpened
import seg3102.carhms.domain.identity.events.InvitationCodeUsed
import seg3102.carhms.domain.identity.factories.AccountFactory
import seg3102.carhms.domain.identity.factories.InvitationCodeFactory
import seg3102.carhms.domain.identity.repositories.AccountRepository
import seg3102.carhms.domain.identity.repositories.InvitationRepository
import seg3102.carhms.domain.identity.valueobjects.PasswordHash
import seg3102.carhms.domain.identity.valueobjects.Role
import java.time.Clock
import java.time.LocalDateTime
import java.util.UUID

class IdentityFacadeImpl(
    private val invitationRepository: InvitationRepository,
    private val accountRepository: AccountRepository,
    private val accountFactory: AccountFactory,
    private val eventPublisher: DomainEventPublisher,
    private val clock: Clock,
    private val invitationCodeFactory: InvitationCodeFactory? = null
) : IdentityFacade {

    override fun validateInvitation(code: String, email: String) {
        val invitation = invitationRepository.findByCode(code)
            ?: throw DomainException("Le code d'invitation '$code' est invalide ou inconnu.")
        if (invitation.used) {
            throw DomainException("Le code d'invitation '$code' a déjà été utilisé.")
        }
        if (!invitation.isValid(email)) {
            throw DomainException("Le code d'invitation '$code' ne correspond pas au courriel fourni.")
        }
    }

    override fun openAccount(
        memberId: UUID,
        email: String,
        passwordHash: PasswordHash,
        code: String
    ): UUID {
        val invitation = invitationRepository.findByCode(code)
            ?: throw DomainException("Le code d'invitation '$code' est invalide ou inconnu.")
        if (!invitation.isValid(email)) {
            throw DomainException("Le code d'invitation '$code' est invalide ou déjà utilisé.")
        }
        if (accountRepository.findByEmail(email) != null) {
            throw DomainException("Un compte utilisateur existe déjà pour le courriel '$email'.")
        }

        val account = accountFactory.create(
            memberId = memberId,
            email = email,
            passwordHash = passwordHash,
            roles = setOf(Role.HIKER)
        )
        account.activate()
        accountRepository.save(account)

        invitation.markAsUsed()
        invitationRepository.save(invitation)

        val now = LocalDateTime.now(clock)
        eventPublisher.publish(
            AccountOpened(
                accountId = account.id,
                memberId = memberId,
                email = email,
                occurredAt = now
            )
        )
        eventPublisher.publish(
            InvitationCodeUsed(
                invitationId = invitation.id,
                code = invitation.code,
                email = invitation.email,
                memberId = memberId,
                occurredAt = now
            )
        )

        return account.id
    }

    override fun assignRole(memberId: UUID, role: Role) {
        val account = accountRepository.findByMemberId(memberId) ?: return
        account.assignRole(role)
        accountRepository.save(account)
    }

    override fun isAdmin(actorId: UUID): Boolean {
        val account = accountRepository.findByMemberId(actorId)
            ?: accountRepository.findById(actorId)
            ?: return false
        return account.active && account.hasRole(Role.ADMIN)
    }

    override fun findFirstAdmin(): Account? =
        accountRepository.findAll().firstOrNull { it.active && it.hasRole(Role.ADMIN) }

    override fun findAccountByEmail(email: String): Account? =
        accountRepository.findByEmail(email)

    override fun findAccountByMemberId(memberId: UUID): Account? =
        accountRepository.findByMemberId(memberId)

    override fun findAllInvitations(): List<InvitationCode> =
        invitationRepository.findAll().sortedByDescending { it.issuedAt }

    override fun issueInvitation(code: String, email: String, issuedBy: UUID): InvitationCode {
        if (!isAdmin(issuedBy)) {
            throw DomainException("Seul un administrateur peut générer un code d'invitation.")
        }
        val normalizedCode = code.trim().uppercase()
        if (invitationRepository.findByCode(normalizedCode) != null) {
            throw DomainException("Le code d'invitation '$normalizedCode' existe déjà.")
        }
        val now = LocalDateTime.now(clock)
        val factory = invitationCodeFactory
            ?: throw DomainException("Fabrique de codes d'invitation non configurée.")
        val invitation = factory.create(
            code = normalizedCode,
            email = email.trim(),
            issuedAt = now
        )
        return invitationRepository.save(invitation)
    }
}
