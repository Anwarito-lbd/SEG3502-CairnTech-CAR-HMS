package seg3102.carhms.infrastructure.persistence.adapters

import com.fasterxml.jackson.core.type.TypeReference
import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.stereotype.Repository
import seg3102.carhms.domain.hike.entities.Hike
import seg3102.carhms.domain.hike.entities.Registration
import seg3102.carhms.domain.hike.repositories.HikeRepository
import seg3102.carhms.domain.hike.valueobjects.CancellationReason
import seg3102.carhms.domain.hike.valueobjects.Capacity
import seg3102.carhms.domain.hike.valueobjects.HikeSchedule
import seg3102.carhms.domain.hike.valueobjects.HikeStatus
import seg3102.carhms.domain.hike.valueobjects.MeetingPoint
import seg3102.carhms.domain.hike.valueobjects.RegistrationStatus
import seg3102.carhms.domain.identity.entities.Account
import seg3102.carhms.domain.identity.entities.InvitationCode
import seg3102.carhms.domain.identity.repositories.AccountRepository
import seg3102.carhms.domain.identity.repositories.InvitationRepository
import seg3102.carhms.domain.identity.valueobjects.PasswordHash
import seg3102.carhms.domain.identity.valueobjects.Role
import seg3102.carhms.domain.member.entities.LeaderCertification
import seg3102.carhms.domain.member.entities.Member
import seg3102.carhms.domain.member.repositories.MemberRepository
import seg3102.carhms.domain.member.valueobjects.Address
import seg3102.carhms.domain.member.valueobjects.EmergencyContact
import seg3102.carhms.domain.member.valueobjects.LegalGuardian
import seg3102.carhms.domain.member.valueobjects.LiabilityWaiver
import seg3102.carhms.domain.member.valueobjects.MembershipStatus
import seg3102.carhms.domain.member.valueobjects.SkillLevel
import seg3102.carhms.domain.notification.entities.Notification
import seg3102.carhms.domain.notification.repositories.NotificationRepository
import seg3102.carhms.domain.notification.valueobjects.EmailMessage
import seg3102.carhms.domain.notification.valueobjects.NotificationStatus
import seg3102.carhms.domain.notification.valueobjects.NotificationType
import seg3102.carhms.domain.notification.valueobjects.WeatherForecast
import seg3102.carhms.domain.trail.entities.Trail
import seg3102.carhms.domain.trail.repositories.TrailRepository
import seg3102.carhms.domain.trail.valueobjects.DifficultyLevel
import seg3102.carhms.domain.trail.valueobjects.GeoCoordinates
import seg3102.carhms.domain.trail.valueobjects.OpeningSeason
import seg3102.carhms.domain.trail.valueobjects.ParkingInformation
import seg3102.carhms.domain.trail.valueobjects.SurfaceType
import seg3102.carhms.infrastructure.persistence.entities.AccountJpaEntity
import seg3102.carhms.infrastructure.persistence.entities.HikeJpaEntity
import seg3102.carhms.infrastructure.persistence.entities.InvitationCodeJpaEntity
import seg3102.carhms.infrastructure.persistence.entities.MemberJpaEntity
import seg3102.carhms.infrastructure.persistence.entities.NotificationJpaEntity
import seg3102.carhms.infrastructure.persistence.entities.RegistrationJpaEntity
import seg3102.carhms.infrastructure.persistence.entities.TrailJpaEntity
import seg3102.carhms.infrastructure.persistence.springdata.SpringDataAccountRepository
import seg3102.carhms.infrastructure.persistence.springdata.SpringDataHikeRepository
import seg3102.carhms.infrastructure.persistence.springdata.SpringDataInvitationRepository
import seg3102.carhms.infrastructure.persistence.springdata.SpringDataMemberRepository
import seg3102.carhms.infrastructure.persistence.springdata.SpringDataNotificationRepository
import seg3102.carhms.infrastructure.persistence.springdata.SpringDataTrailRepository
import java.time.Duration
import java.time.LocalDate
import java.time.MonthDay
import java.util.UUID

@Repository
class JpaTrailRepository(
    private val springData: SpringDataTrailRepository,
    private val objectMapper: ObjectMapper
) : TrailRepository {

    override fun findById(id: UUID): Trail? =
        springData.findById(id).orElse(null)?.toDomain()

    override fun findByNccId(nccId: String): Trail? =
        springData.findByNccIdIgnoreCase(nccId)?.toDomain()

    override fun findByNameContaining(name: String): List<Trail> =
        springData.findByNameContainingIgnoreCase(name).map { it.toDomain() }

    override fun findAll(): List<Trail> =
        springData.findAll().map { it.toDomain() }

    override fun save(trail: Trail): Trail {
        val saved = springData.save(trail.toEntity())
        return saved.toDomain()
    }

    private fun Trail.toEntity(): TrailJpaEntity {
        val seasonsStr = openingSeasons.joinToString(";") { s ->
            "${"%02d".format(s.start.monthValue)}-${"%02d".format(s.start.dayOfMonth)}..${"%02d".format(s.end.monthValue)}-${"%02d".format(s.end.dayOfMonth)}"
        }
        val routeJson = objectMapper.writeValueAsString(
            routePoints.map { listOf(it.latitude, it.longitude) }
        )
        return TrailJpaEntity(
            id = id,
            nccId = nccId,
            name = name,
            difficulty = difficulty.name,
            surface = surface.name,
            hikingAllowed = hikingAllowed,
            openingSeasonsSerialized = seasonsStr,
            latitude = coordinates.latitude,
            longitude = coordinates.longitude,
            routePointsJson = routeJson,
            parkingDescription = parkingInformation?.description,
            sector = sector,
            trailType = trailType
        )
    }

    private fun TrailJpaEntity.toDomain(): Trail {
        val seasons = openingSeasonsSerialized.split(";")
            .filter { it.isNotBlank() }
            .map { token ->
                val parts = token.split("..")
                val startParts = parts[0].split("-")
                val endParts = parts[1].split("-")
                OpeningSeason(
                    start = MonthDay.of(startParts[0].toInt(), startParts[1].toInt()),
                    end = MonthDay.of(endParts[0].toInt(), endParts[1].toInt())
                )
            }
            .ifEmpty { listOf(OpeningSeason.ALL_YEAR) }

        val parsedRoute: List<GeoCoordinates> = runCatching {
            val raw: List<List<Double>> = objectMapper.readValue(
                routePointsJson,
                object : TypeReference<List<List<Double>>>() {}
            )
            raw.filter { it.size >= 2 }.map { GeoCoordinates(it[0], it[1]) }
        }.getOrDefault(emptyList())

        return Trail(
            id = id,
            nccId = nccId,
            name = name,
            difficulty = DifficultyLevel.valueOf(difficulty),
            surface = SurfaceType.valueOf(surface),
            hikingAllowed = hikingAllowed,
            openingSeasons = seasons,
            coordinates = GeoCoordinates(latitude, longitude),
            parkingInformation = parkingDescription?.takeIf { it.isNotBlank() }?.let { ParkingInformation(it) },
            routePoints = parsedRoute,
            sector = sector,
            trailType = trailType
        )
    }
}

@Repository
class JpaMemberRepository(
    private val springData: SpringDataMemberRepository
) : MemberRepository {

    override fun findById(id: UUID): Member? =
        springData.findById(id).orElse(null)?.toDomain()

    override fun findByEmail(email: String): Member? =
        springData.findByEmailIgnoreCase(email.trim())?.toDomain()

    override fun findAll(): List<Member> =
        springData.findAll().map { it.toDomain() }

    override fun save(member: Member): Member =
        springData.save(member.toEntity()).toDomain()

    override fun deleteById(id: UUID) {
        if (springData.existsById(id)) {
            springData.deleteById(id)
        }
    }

    private fun Member.toEntity(): MemberJpaEntity = MemberJpaEntity(
        id = id,
        firstName = firstName,
        lastName = lastName,
        birthDate = birthDate,
        email = email,
        phone = phone,
        addressStreet = address.street,
        addressCity = address.city,
        addressProvince = address.province,
        addressPostalCode = address.postalCode,
        emergencyContactName = emergencyContact.name,
        emergencyContactPhone = emergencyContact.phone,
        legalGuardianName = legalGuardian?.name,
        waiverAcceptedAt = liabilityWaiver.acceptedAt,
        status = status.name,
        skillLevel = skillLevel.name,
        certNumber = leaderCertification?.certificationNumber,
        certIssuedAt = leaderCertification?.issuedAt,
        certExpiresAt = leaderCertification?.expiresAt,
        certMaxLevel = leaderCertification?.maximumLevel?.name,
        certApprovedBy = leaderCertification?.approvedBy
    )

    private fun MemberJpaEntity.toDomain(): Member {
        val cert = if (certNumber != null && certIssuedAt != null && certExpiresAt != null && certMaxLevel != null) {
            LeaderCertification(
                certificationNumber = certNumber!!,
                issuedAt = certIssuedAt!!,
                expiresAt = certExpiresAt!!,
                maximumLevel = SkillLevel.valueOf(certMaxLevel!!),
                approvedBy = certApprovedBy
            )
        } else {
            null
        }
        return Member(
            id = id,
            firstName = firstName,
            lastName = lastName,
            birthDate = birthDate,
            email = email,
            phone = phone,
            address = Address(addressStreet, addressCity, addressProvince, addressPostalCode),
            emergencyContact = EmergencyContact(emergencyContactName, emergencyContactPhone),
            legalGuardian = legalGuardianName?.takeIf { it.isNotBlank() }?.let { LegalGuardian(it) },
            liabilityWaiver = LiabilityWaiver(waiverAcceptedAt),
            status = MembershipStatus.valueOf(status),
            skillLevel = SkillLevel.valueOf(skillLevel),
            leaderCertification = cert
        )
    }
}

@Repository
class JpaAccountRepository(
    private val springData: SpringDataAccountRepository
) : AccountRepository {

    override fun findById(id: UUID): Account? =
        springData.findById(id).orElse(null)?.toDomain()

    override fun findByMemberId(memberId: UUID): Account? =
        springData.findByMemberId(memberId)?.toDomain()

    override fun findByEmail(email: String): Account? =
        springData.findByEmailIgnoreCase(email.trim())?.toDomain()

    override fun findAll(): List<Account> =
        springData.findAll().map { it.toDomain() }

    override fun save(account: Account): Account =
        springData.save(account.toEntity()).toDomain()

    private fun Account.toEntity(): AccountJpaEntity = AccountJpaEntity(
        id = id,
        memberId = memberId,
        email = email,
        passwordHash = passwordHash.hash,
        active = active,
        rolesCsv = roles.joinToString(",") { it.name }
    )

    private fun AccountJpaEntity.toDomain(): Account = Account(
        id = id,
        memberId = memberId,
        email = email,
        passwordHash = PasswordHash(passwordHash),
        active = active,
        initialRoles = rolesCsv.split(",").filter { it.isNotBlank() }.map { Role.valueOf(it.trim()) }.toSet()
    )
}

@Repository
class JpaInvitationRepository(
    private val springData: SpringDataInvitationRepository
) : InvitationRepository {

    override fun findByCode(code: String): InvitationCode? =
        springData.findByCodeIgnoreCase(code.trim())?.toDomain()

    override fun findAll(): List<InvitationCode> =
        springData.findAll().map { it.toDomain() }

    override fun save(invitation: InvitationCode): InvitationCode =
        springData.save(
            InvitationCodeJpaEntity(
                id = invitation.id,
                code = invitation.code,
                email = invitation.email,
                issuedAt = invitation.issuedAt,
                used = invitation.used
            )
        ).toDomain()

    private fun InvitationCodeJpaEntity.toDomain(): InvitationCode = InvitationCode(
        id = id,
        code = code,
        email = email,
        issuedAt = issuedAt,
        used = used
    )
}

@Repository
class JpaHikeRepository(
    private val springData: SpringDataHikeRepository
) : HikeRepository {

    override fun save(hike: Hike): Hike {
        val entity = HikeJpaEntity(
            id = hike.id,
            trailId = hike.trailId,
            hikeLeaderId = hike.hikeLeaderId,
            title = hike.title,
            description = hike.description,
            difficulty = hike.difficulty.name,
            startDateTime = hike.schedule.startDateTime,
            registrationDeadline = hike.schedule.registrationDeadline,
            durationMinutes = hike.schedule.duration.toMinutes(),
            maximumParticipants = hike.capacity.maximumParticipants,
            meetingLatitude = hike.meetingPoint.latitude,
            meetingLongitude = hike.meetingPoint.longitude,
            status = hike.status.name,
            closedBy = hike.closedBy,
            cancelledById = hike.cancelledById,
            cancellationReason = hike.cancellationReason?.description,
            reminderSentAt = hike.reminderSentAt
        )
        entity.registrations = hike.registrations.map { reg ->
            RegistrationJpaEntity(
                id = reg.id,
                hike = entity,
                memberId = reg.memberId,
                registeredAt = reg.registeredAt,
                registrationOrder = reg.registrationOrder,
                status = reg.status.name
            )
        }.toMutableList()
        return springData.save(entity).toDomain()
    }

    override fun findById(hikeId: UUID): Hike? =
        springData.findById(hikeId).orElse(null)?.toDomain()

    override fun findOpenHikes(): List<Hike> =
        springData.findByStatusIn(listOf(HikeStatus.OPEN.name, HikeStatus.FULL.name))
            .map { it.toDomain() }

    override fun findDueForReminder(date: LocalDate): List<Hike> {
        val targetHikeDate = date.plusDays(1)
        return springData.findAll()
            .asSequence()
            .filter {
                it.startDateTime.toLocalDate() == targetHikeDate &&
                    it.status != HikeStatus.CANCELLED.name &&
                    it.status != HikeStatus.SUSPENDED_NO_LEADER.name &&
                    it.reminderSentAt == null
            }
            .map { it.toDomain() }
            .toList()
    }

    override fun findAll(): List<Hike> =
        springData.findAll().map { it.toDomain() }

    private fun HikeJpaEntity.toDomain(): Hike = Hike(
        id = id,
        trailId = trailId,
        hikeLeaderId = hikeLeaderId,
        title = title,
        description = description,
        difficulty = DifficultyLevel.valueOf(difficulty),
        schedule = HikeSchedule(
            startDateTime = startDateTime,
            registrationDeadline = registrationDeadline,
            duration = Duration.ofMinutes(durationMinutes)
        ),
        capacity = Capacity(maximumParticipants),
        meetingPoint = MeetingPoint(meetingLatitude, meetingLongitude),
        status = HikeStatus.valueOf(status),
        closedBy = closedBy,
        cancelledById = cancelledById,
        cancellationReason = cancellationReason?.takeIf { it.isNotBlank() }?.let { CancellationReason(it) },
        initialRegistrations = registrations.map { reg ->
            Registration(
                id = reg.id,
                memberId = reg.memberId,
                registeredAt = reg.registeredAt,
                registrationOrder = reg.registrationOrder,
                status = RegistrationStatus.valueOf(reg.status)
            )
        },
        reminderSentAt = reminderSentAt
    )
}

@Repository
class JpaNotificationRepository(
    private val springData: SpringDataNotificationRepository
) : NotificationRepository {

    override fun save(notification: Notification): Notification {
        val saved = springData.save(
            NotificationJpaEntity(
                id = notification.id,
                recipientId = notification.recipientId,
                hikeId = notification.hikeId,
                type = notification.type.name,
                recipientEmail = notification.emailMessage.recipientEmail,
                subject = notification.emailMessage.subject,
                body = notification.emailMessage.body,
                forecastAt = notification.weatherForecast?.forecastAt,
                rainExpected = notification.weatherForecast?.rainExpected,
                snowExpected = notification.weatherForecast?.snowExpected,
                forecastSummary = notification.weatherForecast?.summary,
                createdAt = notification.createdAt,
                status = notification.status.name,
                sentAt = notification.sentAt
            )
        )
        return saved.toDomain()
    }

    override fun findById(id: UUID): Notification? =
        springData.findById(id).orElse(null)?.toDomain()

    override fun findByHikeIdAndType(hikeId: UUID, type: NotificationType): List<Notification> =
        springData.findByHikeIdAndType(hikeId, type.name).map { it.toDomain() }

    override fun findAll(): List<Notification> =
        springData.findAll().map { it.toDomain() }

    private fun NotificationJpaEntity.toDomain(): Notification {
        val weather = if (forecastAt != null && rainExpected != null && snowExpected != null) {
            WeatherForecast(
                forecastAt = forecastAt!!,
                rainExpected = rainExpected!!,
                snowExpected = snowExpected!!,
                summary = forecastSummary ?: ""
            )
        } else {
            null
        }
        return Notification(
            id = id,
            recipientId = recipientId,
            hikeId = hikeId,
            type = NotificationType.valueOf(type),
            emailMessage = EmailMessage(recipientEmail, subject, body),
            weatherForecast = weather,
            createdAt = createdAt,
            status = NotificationStatus.valueOf(status),
            sentAt = sentAt
        )
    }
}
