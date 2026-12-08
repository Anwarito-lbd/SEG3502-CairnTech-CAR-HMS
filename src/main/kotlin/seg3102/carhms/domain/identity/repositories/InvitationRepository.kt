package seg3102.carhms.domain.identity.repositories

import seg3102.carhms.domain.identity.entities.InvitationCode

interface InvitationRepository {
    fun findByCode(code: String): InvitationCode?
    fun findAll(): List<InvitationCode>
    fun save(invitation: InvitationCode): InvitationCode
}
