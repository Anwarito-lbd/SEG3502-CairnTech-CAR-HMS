package seg3102.carhms.domain.member.repositories

import seg3102.carhms.domain.member.entities.Member
import java.util.UUID

interface MemberRepository {
    fun findById(id: UUID): Member?
    fun findByEmail(email: String): Member?
    fun findAll(): List<Member>
    fun save(member: Member): Member
    fun deleteById(id: UUID)
}
