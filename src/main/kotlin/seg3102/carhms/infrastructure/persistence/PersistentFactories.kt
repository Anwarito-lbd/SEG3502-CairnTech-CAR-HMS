package seg3102.carhms.infrastructure.persistence

import org.springframework.stereotype.Component
import seg3102.carhms.domain.hike.entities.Hike
import seg3102.carhms.domain.hike.entities.Registration
import seg3102.carhms.domain.hike.factories.HikeFactory
import seg3102.carhms.domain.hike.factories.RegistrationFactory
import seg3102.carhms.domain.hike.valueobjects.Capacity
import seg3102.carhms.domain.hike.valueobjects.HikeSchedule
import seg3102.carhms.domain.hike.valueobjects.MeetingPoint
import seg3102.carhms.domain.hike.valueobjects.RegistrationStatus
import seg3102.carhms.domain.identity.entities.Account
import seg3102.carhms.domain.identity.entities.InvitationCode
import seg3102.carhms.domain.identity.factories.AccountFactory
import seg3102.carhms.domain.identity.factories.InvitationCodeFactory
import seg3102.carhms.domain.identity.valueobjects.PasswordHash
import seg3102.carhms.domain.identity.valueobjects.Role
import seg3102.carhms.domain.member.entities.LeaderCertification
import seg3102.carhms.domain.member.entities.Member
import seg3102.carhms.domain.member.factories.CertificationFactory
import seg3102.carhms.domain.member.factories.MemberFactory
import seg3102.carhms.domain.member.valueobjects.Address
import seg3102.carhms.domain.member.valueobjects.EmergencyContact
import seg3102.carhms.domain.member.valueobjects.LegalGuardian
import seg3102.carhms.domain.member.valueobjects.LiabilityWaiver
import seg3102.carhms.domain.member.valueobjects.SkillLevel
import seg3102.carhms.domain.notification.entities.Notification
import seg3102.carhms.domain.notification.factories.NotificationFactory
import seg3102.carhms.domain.notification.valueobjects.EmailMessage
import seg3102.carhms.domain.notification.valueobjects.NotificationType
import seg3102.carhms.domain.notification.valueobjects.WeatherForecast
import seg3102.carhms.domain.trail.entities.Trail
import seg3102.carhms.domain.trail.factories.TrailFactory
import seg3102.carhms.domain.trail.valueobjects.DifficultyLevel
import seg3102.carhms.domain.trail.valueobjects.GeoCoordinates
import seg3102.carhms.domain.trail.valueobjects.OpeningSeason
import seg3102.carhms.domain.trail.valueobjects.ParkingInformation
import seg3102.carhms.domain.trail.valueobjects.SurfaceType
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

/*
 * Fabriques du domaine côté persistance : elles attribuent l'identifiant (UUID) qui sert de clé primaire
 * en base. L'enregistrement est ensuite fait par le dépôt correspondant.
 */

@Component
class PersistentHikeFactory : HikeFactory {
    override fun create(
        hikeLeaderId: UUID,
        trail: Trail,
        title: String,
        description: String,
        schedule: HikeSchedule,
        capacity: Capacity,
        meetingPoint: MeetingPoint
    ): Hike = Hike(
        id = UUID.randomUUID(),
        trailId = trail.id,
        hikeLeaderId = hikeLeaderId,
        title = title.trim(),
        description = description.trim(),
        difficulty = trail.difficulty,
        schedule = schedule,
        capacity = capacity,
        meetingPoint = meetingPoint
    )
}

@Component
class PersistentRegistrationFactory : RegistrationFactory {
    override fun create(
        memberId: UUID,
        registeredAt: LocalDateTime,
        registrationOrder: Long,
        initialStatus: RegistrationStatus
    ): Registration = Registration(UUID.randomUUID(), memberId, registeredAt, registrationOrder, initialStatus)
}

@Component
class PersistentTrailFactory : TrailFactory {
    override fun create(
        nccId: String,
        name: String,
        difficulty: DifficultyLevel,
        surface: SurfaceType,
        hikingAllowed: Boolean,
        openingSeasons: List<OpeningSeason>,
        coordinates: GeoCoordinates,
        parkingInformation: ParkingInformation?
    ): Trail = Trail(
        id = UUID.randomUUID(),
        nccId = nccId,
        name = name,
        difficulty = difficulty,
        surface = surface,
        hikingAllowed = hikingAllowed,
        openingSeasons = openingSeasons,
        coordinates = coordinates,
        parkingInformation = parkingInformation
    )
}

@Component
class PersistentMemberFactory : MemberFactory {
    override fun create(
        firstName: String,
        lastName: String,
        birthDate: LocalDate,
        email: String,
        phone: String,
        address: Address,
        emergencyContact: EmergencyContact,
        legalGuardian: LegalGuardian?,
        liabilityWaiver: LiabilityWaiver,
        skillLevel: SkillLevel
    ): Member = Member(
        id = UUID.randomUUID(),
        firstName = firstName.trim(),
        lastName = lastName.trim(),
        birthDate = birthDate,
        email = email.trim(),
        phone = phone.trim(),
        address = address,
        emergencyContact = emergencyContact,
        legalGuardian = legalGuardian,
        liabilityWaiver = liabilityWaiver,
        skillLevel = skillLevel
    )
}

@Component
class PersistentCertificationFactory : CertificationFactory {
    override fun create(
        certificationNumber: String,
        issuedAt: LocalDate,
        expiresAt: LocalDate,
        maximumLevel: SkillLevel,
        approvedBy: UUID
    ): LeaderCertification = LeaderCertification(certificationNumber.trim(), issuedAt, expiresAt, maximumLevel, approvedBy)
}

@Component
class PersistentAccountFactory : AccountFactory {
    override fun create(memberId: UUID, email: String, passwordHash: PasswordHash, roles: Set<Role>): Account =
        Account(id = UUID.randomUUID(), memberId = memberId, email = email.trim(), passwordHash = passwordHash, initialRoles = roles)
}

@Component
class PersistentInvitationCodeFactory : InvitationCodeFactory {
    override fun create(code: String, email: String, issuedAt: LocalDateTime): InvitationCode =
        InvitationCode(id = UUID.randomUUID(), code = code.trim(), email = email.trim(), issuedAt = issuedAt)
}

@Component
class PersistentNotificationFactory : NotificationFactory {
    override fun create(
        recipientId: UUID,
        hikeId: UUID?,
        type: NotificationType,
        emailMessage: EmailMessage,
        weatherForecast: WeatherForecast?,
        createdAt: LocalDateTime
    ): Notification = Notification(
        id = UUID.randomUUID(),
        recipientId = recipientId,
        hikeId = hikeId,
        type = type,
        emailMessage = emailMessage,
        weatherForecast = weatherForecast,
        createdAt = createdAt
    )
}
