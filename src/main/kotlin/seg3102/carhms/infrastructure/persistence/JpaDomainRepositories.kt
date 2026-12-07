package seg3102.carhms.infrastructure.persistence

import org.springframework.stereotype.Repository
import seg3102.carhms.domain.hike.entities.Hike
import seg3102.carhms.domain.hike.entities.Registration
import seg3102.carhms.domain.hike.repositories.HikeRepository
import seg3102.carhms.domain.hike.valueobjects.CancellationReason
import seg3102.carhms.domain.hike.valueobjects.Capacity
import seg3102.carhms.domain.hike.valueobjects.HikeSchedule
import seg3102.carhms.domain.hike.valueobjects.HikeStatus
import seg3102.carhms.domain.hike.valueobjects.MeetingPoint
import seg3102.carhms.domain.identity.entities.Account
import seg3102.carhms.domain.identity.entities.InvitationCode
import seg3102.carhms.domain.identity.repositories.AccountRepository
import seg3102.carhms.domain.identity.repositories.InvitationRepository
import seg3102.carhms.domain.identity.valueobjects.PasswordHash
import seg3102.carhms.domain.member.entities.LeaderCertification
import seg3102.carhms.domain.member.entities.Member
import seg3102.carhms.domain.member.repositories.MemberRepository
import seg3102.carhms.domain.member.valueobjects.Address
import seg3102.carhms.domain.member.valueobjects.EmergencyContact
import seg3102.carhms.domain.member.valueobjects.LegalGuardian
import seg3102.carhms.domain.member.valueobjects.LiabilityWaiver
import seg3102.carhms.domain.notification.entities.Notification
import seg3102.carhms.domain.notification.repositories.NotificationRepository
import seg3102.carhms.domain.notification.valueobjects.EmailMessage
import seg3102.carhms.domain.notification.valueobjects.NotificationType
import seg3102.carhms.domain.notification.valueobjects.WeatherForecast
import seg3102.carhms.domain.trail.entities.Trail
import seg3102.carhms.domain.trail.repositories.TrailRepository
import seg3102.carhms.domain.trail.valueobjects.GeoCoordinates
import seg3102.carhms.domain.trail.valueobjects.OpeningSeason
import seg3102.carhms.domain.trail.valueobjects.ParkingInformation
import java.time.Duration
import java.time.LocalDate
import java.time.MonthDay
import java.util.UUID

/*
 * Implémentations des dépôts du domaine avec une base de données relationnelle (JPA / PostgreSQL).
 * Les transactions sont ouvertes autour de chaque commande applicative (voir UseCaseTransactions).
 */

@Repository
class JpaMemberRepository(private val jpa: MemberJpaRepository) : MemberRepository {
    override fun findById(id: UUID): Member? = jpa.findById(id).orElse(null)?.toDomain()
    override fun findByEmail(email: String): Member? = jpa.findByEmailIgnoreCase(email.trim())?.toDomain()
    override fun findAll(): List<Member> = jpa.findAll().map { it.toDomain() }
    override fun save(member: Member): Member {
        jpa.save(member.toJpa())
        return member
    }
    override fun deleteById(id: UUID) = jpa.deleteById(id)

    private fun Member.toJpa() = MemberJpa(
        id = id,
        firstName = firstName,
        lastName = lastName,
        birthDate = birthDate,
        email = email.trim(),
        phone = phone,
        street = address.street,
        city = address.city,
        province = address.province,
        postalCode = address.postalCode,
        emergencyContactName = emergencyContact.name,
        emergencyContactPhone = emergencyContact.phone,
        legalGuardianName = legalGuardian?.name,
        waiverAcceptedAt = liabilityWaiver.acceptedAt,
        status = status,
        skillLevel = skillLevel,
        certificationNumber = leaderCertification?.certificationNumber,
        certificationIssuedAt = leaderCertification?.issuedAt,
        certificationExpiresAt = leaderCertification?.expiresAt,
        certificationMaximumLevel = leaderCertification?.maximumLevel,
        certificationApprovedBy = leaderCertification?.approvedBy
    )

    private fun MemberJpa.toDomain() = Member(
        id = id,
        firstName = firstName,
        lastName = lastName,
        birthDate = birthDate,
        email = email,
        phone = phone,
        address = Address(street, city, province, postalCode),
        emergencyContact = EmergencyContact(emergencyContactName, emergencyContactPhone),
        legalGuardian = legalGuardianName?.let { LegalGuardian(it) },
        liabilityWaiver = LiabilityWaiver(waiverAcceptedAt),
        status = status,
        skillLevel = skillLevel,
        leaderCertification = certificationNumber?.let {
            LeaderCertification(
                certificationNumber = it,
                issuedAt = certificationIssuedAt!!,
                expiresAt = certificationExpiresAt!!,
                maximumLevel = certificationMaximumLevel!!,
                approvedBy = certificationApprovedBy
            )
        }
    )
}

@Repository
class JpaAccountRepository(private val jpa: AccountJpaRepository) : AccountRepository {
    override fun findById(id: UUID): Account? = jpa.findById(id).orElse(null)?.toDomain()
    override fun findByMemberId(memberId: UUID): Account? = jpa.findByMemberId(memberId)?.toDomain()
    override fun findByEmail(email: String): Account? = jpa.findByEmailIgnoreCase(email.trim())?.toDomain()
    override fun findAll(): List<Account> = jpa.findAll().map { it.toDomain() }
    override fun save(account: Account): Account {
        jpa.save(
            AccountJpa(
                id = account.id,
                memberId = account.memberId,
                email = account.email.trim(),
                passwordHash = account.passwordHash.hash,
                active = account.active,
                roles = account.roles.toMutableSet()
            )
        )
        return account
    }

    private fun AccountJpa.toDomain() = Account(
        id = id,
        memberId = memberId,
        email = email,
        passwordHash = PasswordHash(passwordHash),
        active = active,
        initialRoles = roles.toSet()
    )
}

@Repository
class JpaInvitationRepository(private val jpa: InvitationCodeJpaRepository) : InvitationRepository {
    override fun findByCode(code: String): InvitationCode? = jpa.findByCode(code.trim())?.let {
        InvitationCode(id = it.id, code = it.code, email = it.email, issuedAt = it.issuedAt, used = it.used)
    }

    override fun save(invitation: InvitationCode): InvitationCode {
        jpa.save(
            InvitationCodeJpa(
                id = invitation.id,
                code = invitation.code,
                email = invitation.email,
                issuedAt = invitation.issuedAt,
                used = invitation.used
            )
        )
        return invitation
    }
}

@Repository
class JpaTrailRepository(private val jpa: TrailJpaRepository) : TrailRepository {
    override fun findById(id: UUID): Trail? = jpa.findById(id).orElse(null)?.toDomain()
    override fun findByNccId(nccId: String): Trail? = jpa.findByNccId(nccId)?.toDomain()
    override fun findByNameContaining(name: String): List<Trail> =
        jpa.findByNameContainingIgnoreCase(name.trim()).map { it.toDomain() }
    override fun findAll(): List<Trail> = jpa.findAll().map { it.toDomain() }
    override fun save(trail: Trail): Trail {
        jpa.save(
            TrailJpa(
                id = trail.id,
                nccId = trail.nccId,
                name = trail.name,
                difficulty = trail.difficulty,
                surface = trail.surface,
                hikingAllowed = trail.hikingAllowed,
                openingSeasons = trail.openingSeasons.joinToString(";") { "${it.start}/${it.end}" },
                latitude = trail.coordinates.latitude,
                longitude = trail.coordinates.longitude,
                parkingInformation = trail.parkingInformation?.description
            )
        )
        return trail
    }

    private fun TrailJpa.toDomain() = Trail(
        id = id,
        nccId = nccId,
        name = name,
        difficulty = difficulty,
        surface = surface,
        hikingAllowed = hikingAllowed,
        openingSeasons = openingSeasons.split(";").filter { it.isNotBlank() }.map { season ->
            val (start, end) = season.split("/")
            OpeningSeason(MonthDay.parse(start), MonthDay.parse(end))
        },
        coordinates = GeoCoordinates(latitude, longitude),
        parkingInformation = parkingInformation?.let { ParkingInformation(it) }
    )
}

@Repository
class JpaHikeRepository(private val jpa: HikeJpaRepository) : HikeRepository {
    override fun save(hike: Hike): Hike {
        jpa.save(hike.toJpa())
        return hike
    }

    override fun findById(hikeId: UUID): Hike? = jpa.findById(hikeId).orElse(null)?.toDomain()

    override fun findOpenHikes(): List<Hike> =
        findAll().filter { it.status == HikeStatus.OPEN || it.status == HikeStatus.FULL }

    /** Même sémantique que le stub du livrable 2 : [date] est le jour J-1, la randonnée a lieu le lendemain. */
    override fun findDueForReminder(date: LocalDate): List<Hike> {
        val targetHikeDate = date.plusDays(1)
        return findAll().filter {
            it.schedule.startDateTime.toLocalDate() == targetHikeDate &&
                it.status != HikeStatus.CANCELLED &&
                it.status != HikeStatus.SUSPENDED_NO_LEADER &&
                it.reminderSentAt == null
        }
    }

    override fun findAll(): List<Hike> = jpa.findAll().map { it.toDomain() }

    private fun Hike.toJpa() = HikeJpa(
        id = id,
        trailId = trailId,
        hikeLeaderId = hikeLeaderId,
        title = title,
        description = description,
        difficulty = difficulty,
        startDateTime = schedule.startDateTime,
        registrationDeadline = schedule.registrationDeadline,
        durationMinutes = schedule.duration.toMinutes(),
        capacity = capacity.maximumParticipants,
        meetingLatitude = meetingPoint.latitude,
        meetingLongitude = meetingPoint.longitude,
        status = status,
        closedBy = closedBy,
        cancelledById = cancelledById,
        cancellationReason = cancellationReason?.description,
        reminderSentAt = reminderSentAt,
        registrations = registrations.map {
            RegistrationJpa(
                id = it.id,
                memberId = it.memberId,
                registeredAt = it.registeredAt,
                registrationOrder = it.registrationOrder,
                status = it.status
            )
        }.toMutableList()
    )

    private fun HikeJpa.toDomain() = Hike(
        id = id,
        trailId = trailId,
        hikeLeaderId = hikeLeaderId,
        title = title,
        description = description,
        difficulty = difficulty,
        schedule = HikeSchedule(startDateTime, registrationDeadline, Duration.ofMinutes(durationMinutes)),
        capacity = Capacity(capacity),
        meetingPoint = MeetingPoint(meetingLatitude, meetingLongitude),
        status = status,
        closedBy = closedBy,
        cancelledById = cancelledById,
        cancellationReason = cancellationReason?.let { CancellationReason(it) },
        initialRegistrations = registrations.sortedBy { it.registrationOrder }.map {
            Registration(
                id = it.id,
                memberId = it.memberId,
                registeredAt = it.registeredAt,
                registrationOrder = it.registrationOrder,
                status = it.status
            )
        },
        reminderSentAt = reminderSentAt
    )
}

@Repository
class JpaNotificationRepository(private val jpa: NotificationJpaRepository) : NotificationRepository {
    override fun save(notification: Notification): Notification {
        jpa.save(
            NotificationJpa(
                id = notification.id,
                recipientId = notification.recipientId,
                hikeId = notification.hikeId,
                type = notification.type,
                recipientEmail = notification.emailMessage.recipientEmail,
                subject = notification.emailMessage.subject,
                body = notification.emailMessage.body,
                forecastAt = notification.weatherForecast?.forecastAt,
                rainExpected = notification.weatherForecast?.rainExpected,
                snowExpected = notification.weatherForecast?.snowExpected,
                forecastSummary = notification.weatherForecast?.summary,
                createdAt = notification.createdAt,
                status = notification.status,
                sentAt = notification.sentAt
            )
        )
        return notification
    }

    override fun findById(id: UUID): Notification? = jpa.findById(id).orElse(null)?.toDomain()
    override fun findByHikeIdAndType(hikeId: UUID, type: NotificationType): List<Notification> =
        jpa.findByHikeIdAndType(hikeId, type).map { it.toDomain() }
    override fun findAll(): List<Notification> = jpa.findAll().map { it.toDomain() }

    private fun NotificationJpa.toDomain() = Notification(
        id = id,
        recipientId = recipientId,
        hikeId = hikeId,
        type = type,
        emailMessage = EmailMessage(recipientEmail, subject, body),
        weatherForecast = forecastAt?.let {
            WeatherForecast(it, rainExpected == true, snowExpected == true, forecastSummary.orEmpty())
        },
        createdAt = createdAt,
        status = status,
        sentAt = sentAt
    )
}
