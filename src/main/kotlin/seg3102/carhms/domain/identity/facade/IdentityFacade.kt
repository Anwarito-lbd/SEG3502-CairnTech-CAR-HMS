package seg3102.carhms.domain.identity.facade

import seg3102.carhms.domain.identity.entities.Account
import seg3102.carhms.domain.identity.entities.InvitationCode
import seg3102.carhms.domain.identity.valueobjects.PasswordHash
import seg3102.carhms.domain.identity.valueobjects.Role
import java.util.UUID

interface IdentityFacade {
    fun validateInvitation(code: String, email: String)
    fun openAccount(
        memberId: UUID,
        email: String,
        passwordHash: PasswordHash,
        code: String
    ): UUID
    fun assignRole(memberId: UUID, role: Role)
    fun isAdmin(actorId: UUID): Boolean
    fun findFirstAdmin(): Account?
    fun findAccountByEmail(email: String): Account?
    fun findAccountByMemberId(memberId: UUID): Account?
    fun findAllInvitations(): List<InvitationCode>
    fun issueInvitation(code: String, email: String, issuedBy: UUID): InvitationCode
}
