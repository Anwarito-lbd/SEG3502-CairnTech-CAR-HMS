package seg3102.carhms.stubs

import seg3102.carhms.domain.hike.entities.Hike
import seg3102.carhms.domain.hike.repositories.HikeRepository
import seg3102.carhms.domain.hike.valueobjects.HikeStatus
import seg3102.carhms.domain.identity.entities.Account
import seg3102.carhms.domain.identity.entities.InvitationCode
import seg3102.carhms.domain.identity.repositories.AccountRepository
import seg3102.carhms.domain.identity.repositories.InvitationRepository
import seg3102.carhms.domain.member.entities.Member
import seg3102.carhms.domain.member.repositories.MemberRepository
import seg3102.carhms.domain.notification.entities.Notification
import seg3102.carhms.domain.notification.repositories.NotificationRepository
import seg3102.carhms.domain.notification.valueobjects.NotificationType
import seg3102.carhms.domain.trail.entities.Trail
import seg3102.carhms.domain.trail.repositories.TrailRepository
import java.time.LocalDate
import java.util.UUID

class InMemoryHikeRepository : HikeRepository {
    private val store = linkedMapOf<UUID, Hike>()

    override fun save(hike: Hike): Hike {
        store[hike.id] = hike
        return hike
    }

    override fun findById(hikeId: UUID): Hike? = store[hikeId]

    override fun findOpenHikes(): List<Hike> =
        store.values.filter { it.status == HikeStatus.OPEN || it.status == HikeStatus.FULL }

    override fun findDueForReminder(date: LocalDate): List<Hike> {
        val targetHikeDate = date.plusDays(1)
        return store.values.filter {
            it.schedule.startDateTime.toLocalDate() == targetHikeDate &&
                it.status != HikeStatus.CANCELLED &&
                it.status != HikeStatus.SUSPENDED_NO_LEADER &&
                it.reminderSentAt == null
        }
    }

    override fun findAll(): List<Hike> = store.values.toList()

    fun clear() = store.clear()
}

class InMemoryTrailRepository : TrailRepository {
    private val store = linkedMapOf<UUID, Trail>()

    override fun findById(id: UUID): Trail? = store[id]

    override fun findByNccId(nccId: String): Trail? =
        store.values.firstOrNull { it.nccId.equals(nccId, ignoreCase = true) }

    override fun findByNameContaining(name: String): List<Trail> =
        store.values.filter { it.name.contains(name, ignoreCase = true) }

    override fun findAll(): List<Trail> = store.values.toList()

    override fun save(trail: Trail): Trail {
        store[trail.id] = trail
        return trail
    }

    fun clear() = store.clear()
}

class InMemoryMemberRepository : MemberRepository {
    private val store = linkedMapOf<UUID, Member>()

    override fun findById(id: UUID): Member? = store[id]

    override fun findByEmail(email: String): Member? =
        store.values.firstOrNull { it.email.equals(email.trim(), ignoreCase = true) }

    override fun findAll(): List<Member> = store.values.toList()

    override fun save(member: Member): Member {
        store[member.id] = member
        return member
    }

    override fun deleteById(id: UUID) {
        store.remove(id)
    }

    fun clear() = store.clear()
}

class InMemoryAccountRepository : AccountRepository {
    private val store = linkedMapOf<UUID, Account>()

    override fun findById(id: UUID): Account? = store[id]

    override fun findByMemberId(memberId: UUID): Account? =
        store.values.firstOrNull { it.memberId == memberId }

    override fun findByEmail(email: String): Account? =
        store.values.firstOrNull { it.email.equals(email.trim(), ignoreCase = true) }

    override fun findAll(): List<Account> = store.values.toList()

    override fun save(account: Account): Account {
        store[account.id] = account
        return account
    }

    fun clear() = store.clear()
}

class InMemoryInvitationRepository : InvitationRepository {
    private val store = linkedMapOf<String, InvitationCode>()

    override fun findByCode(code: String): InvitationCode? = store[code]

    override fun findAll(): List<InvitationCode> = store.values.toList()

    override fun save(invitation: InvitationCode): InvitationCode {
        store[invitation.code] = invitation
        return invitation
    }

    fun clear() = store.clear()
}

class InMemoryNotificationRepository : NotificationRepository {
    private val store = linkedMapOf<UUID, Notification>()

    override fun save(notification: Notification): Notification {
        store[notification.id] = notification
        return notification
    }

    override fun findById(id: UUID): Notification? = store[id]

    override fun findByHikeIdAndType(hikeId: UUID, type: NotificationType): List<Notification> =
        store.values.filter { it.hikeId == hikeId && it.type == type }

    override fun findAll(): List<Notification> = store.values.toList()

    fun clear() = store.clear()
}
