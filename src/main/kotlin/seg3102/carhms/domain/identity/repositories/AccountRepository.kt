package seg3102.carhms.domain.identity.repositories

import seg3102.carhms.domain.identity.entities.Account
import java.util.UUID

interface AccountRepository {
    fun findById(id: UUID): Account?
    fun findByMemberId(memberId: UUID): Account?
    fun findByEmail(email: String): Account?
    fun findAll(): List<Account>
    fun save(account: Account): Account
}
