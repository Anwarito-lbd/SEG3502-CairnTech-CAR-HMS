package seg3102.carhms.infrastructure.persistence

import org.springframework.data.jpa.repository.JpaRepository
import seg3102.carhms.domain.notification.valueobjects.NotificationType
import java.util.UUID

interface MemberJpaRepository : JpaRepository<MemberJpa, UUID> {
    fun findByEmailIgnoreCase(email: String): MemberJpa?
}

interface AccountJpaRepository : JpaRepository<AccountJpa, UUID> {
    fun findByMemberId(memberId: UUID): AccountJpa?
    fun findByEmailIgnoreCase(email: String): AccountJpa?
}

interface InvitationCodeJpaRepository : JpaRepository<InvitationCodeJpa, UUID> {
    fun findByCode(code: String): InvitationCodeJpa?
}

interface TrailJpaRepository : JpaRepository<TrailJpa, UUID> {
    fun findByNccId(nccId: String): TrailJpa?
    fun findByNameContainingIgnoreCase(name: String): List<TrailJpa>
}

interface HikeJpaRepository : JpaRepository<HikeJpa, UUID>

interface NotificationJpaRepository : JpaRepository<NotificationJpa, UUID> {
    fun findByHikeIdAndType(hikeId: UUID, type: NotificationType): List<NotificationJpa>
}
