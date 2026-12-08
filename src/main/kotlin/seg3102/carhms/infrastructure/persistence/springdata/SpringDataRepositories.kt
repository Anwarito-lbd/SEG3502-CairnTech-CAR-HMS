package seg3102.carhms.infrastructure.persistence.springdata

import org.springframework.data.jpa.repository.JpaRepository
import seg3102.carhms.infrastructure.persistence.entities.AccountJpaEntity
import seg3102.carhms.infrastructure.persistence.entities.HikeJpaEntity
import seg3102.carhms.infrastructure.persistence.entities.InvitationCodeJpaEntity
import seg3102.carhms.infrastructure.persistence.entities.MemberJpaEntity
import seg3102.carhms.infrastructure.persistence.entities.NotificationJpaEntity
import seg3102.carhms.infrastructure.persistence.entities.TrailJpaEntity
import java.util.UUID

interface SpringDataTrailRepository : JpaRepository<TrailJpaEntity, UUID> {
    fun findByNccIdIgnoreCase(nccId: String): TrailJpaEntity?
    fun findByNameContainingIgnoreCase(name: String): List<TrailJpaEntity>
}

interface SpringDataMemberRepository : JpaRepository<MemberJpaEntity, UUID> {
    fun findByEmailIgnoreCase(email: String): MemberJpaEntity?
}

interface SpringDataAccountRepository : JpaRepository<AccountJpaEntity, UUID> {
    fun findByMemberId(memberId: UUID): AccountJpaEntity?
    fun findByEmailIgnoreCase(email: String): AccountJpaEntity?
}

interface SpringDataInvitationRepository : JpaRepository<InvitationCodeJpaEntity, UUID> {
    fun findByCodeIgnoreCase(code: String): InvitationCodeJpaEntity?
}

interface SpringDataHikeRepository : JpaRepository<HikeJpaEntity, UUID> {
    fun findByStatusIn(statuses: Collection<String>): List<HikeJpaEntity>
}

interface SpringDataNotificationRepository : JpaRepository<NotificationJpaEntity, UUID> {
    fun findByHikeIdAndType(hikeId: UUID, type: String): List<NotificationJpaEntity>
}
