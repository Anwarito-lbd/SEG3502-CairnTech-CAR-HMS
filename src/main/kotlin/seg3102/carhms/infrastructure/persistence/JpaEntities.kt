package seg3102.carhms.infrastructure.persistence

import jakarta.persistence.CascadeType
import jakarta.persistence.CollectionTable
import jakarta.persistence.Column
import jakarta.persistence.ElementCollection
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.FetchType
import jakarta.persistence.Id
import jakarta.persistence.Index
import jakarta.persistence.JoinColumn
import jakarta.persistence.OneToMany
import jakarta.persistence.OrderBy
import jakarta.persistence.Table
import seg3102.carhms.domain.hike.valueobjects.HikeStatus
import seg3102.carhms.domain.hike.valueobjects.RegistrationStatus
import seg3102.carhms.domain.identity.valueobjects.Role
import seg3102.carhms.domain.member.valueobjects.MembershipStatus
import seg3102.carhms.domain.member.valueobjects.SkillLevel
import seg3102.carhms.domain.notification.valueobjects.NotificationStatus
import seg3102.carhms.domain.notification.valueobjects.NotificationType
import seg3102.carhms.domain.trail.valueobjects.DifficultyLevel
import seg3102.carhms.domain.trail.valueobjects.SurfaceType
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

/*
 * Modèle relationnel (adaptateur de persistance). Ces classes ne sortent jamais de ce paquet :
 * les dépôts JPA les convertissent en agrégats du domaine et inversement.
 */

@Entity
@Table(name = "members")
class MemberJpa(
    @Id var id: UUID,
    var firstName: String,
    var lastName: String,
    var birthDate: LocalDate,
    @Column(unique = true, nullable = false) var email: String,
    var phone: String,
    var street: String,
    var city: String,
    var province: String,
    var postalCode: String,
    var emergencyContactName: String,
    var emergencyContactPhone: String,
    var legalGuardianName: String?,
    var waiverAcceptedAt: LocalDateTime,
    @Enumerated(EnumType.STRING) var status: MembershipStatus,
    @Enumerated(EnumType.STRING) var skillLevel: SkillLevel,
    var certificationNumber: String?,
    var certificationIssuedAt: LocalDate?,
    var certificationExpiresAt: LocalDate?,
    @Enumerated(EnumType.STRING) var certificationMaximumLevel: SkillLevel?,
    var certificationApprovedBy: UUID?
)

@Entity
@Table(name = "accounts")
class AccountJpa(
    @Id var id: UUID,
    @Column(unique = true, nullable = false) var memberId: UUID,
    @Column(unique = true, nullable = false) var email: String,
    // Empreinte BCrypt uniquement : le mot de passe en clair n'est jamais stocké
    @Column(nullable = false) var passwordHash: String,
    var active: Boolean,
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "account_roles", joinColumns = [JoinColumn(name = "account_id")])
    @Enumerated(EnumType.STRING)
    @Column(name = "role")
    var roles: MutableSet<Role> = mutableSetOf()
)

@Entity
@Table(name = "invitation_codes")
class InvitationCodeJpa(
    @Id var id: UUID,
    @Column(unique = true, nullable = false) var code: String,
    var email: String,
    var issuedAt: LocalDateTime,
    var used: Boolean
)

@Entity
@Table(name = "trails")
class TrailJpa(
    @Id var id: UUID,
    @Column(unique = true, nullable = false) var nccId: String,
    var name: String,
    @Enumerated(EnumType.STRING) var difficulty: DifficultyLevel,
    @Enumerated(EnumType.STRING) var surface: SurfaceType,
    var hikingAllowed: Boolean,
    /** Saisons d'ouverture sérialisées « MM-dd/MM-dd » séparées par « ; ». */
    var openingSeasons: String,
    var latitude: Double,
    var longitude: Double,
    var parkingInformation: String?
)

@Entity
@Table(name = "hikes", indexes = [Index(columnList = "trailId"), Index(columnList = "startDateTime")])
class HikeJpa(
    @Id var id: UUID,
    var trailId: UUID,
    var hikeLeaderId: UUID,
    var title: String,
    @Column(length = 4000) var description: String,
    @Enumerated(EnumType.STRING) var difficulty: DifficultyLevel,
    var startDateTime: LocalDateTime,
    var registrationDeadline: LocalDateTime,
    var durationMinutes: Long,
    var capacity: Int,
    var meetingLatitude: Double,
    var meetingLongitude: Double,
    @Enumerated(EnumType.STRING) var status: HikeStatus,
    var closedBy: String?,
    var cancelledById: UUID?,
    @Column(length = 2000) var cancellationReason: String?,
    var reminderSentAt: LocalDateTime?,
    @OneToMany(cascade = [CascadeType.ALL], orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "hike_id", nullable = false)
    @OrderBy("registrationOrder ASC")
    var registrations: MutableList<RegistrationJpa> = mutableListOf()
)

@Entity
@Table(name = "registrations", indexes = [Index(columnList = "memberId")])
class RegistrationJpa(
    @Id var id: UUID,
    var memberId: UUID,
    var registeredAt: LocalDateTime,
    var registrationOrder: Long,
    @Enumerated(EnumType.STRING) var status: RegistrationStatus
)

@Entity
@Table(name = "notifications", indexes = [Index(columnList = "hikeId")])
class NotificationJpa(
    @Id var id: UUID,
    var recipientId: UUID,
    var hikeId: UUID?,
    @Enumerated(EnumType.STRING) var type: NotificationType,
    var recipientEmail: String,
    @Column(length = 500) var subject: String,
    @Column(length = 4000) var body: String,
    var forecastAt: LocalDateTime?,
    var rainExpected: Boolean?,
    var snowExpected: Boolean?,
    var forecastSummary: String?,
    var createdAt: LocalDateTime,
    @Enumerated(EnumType.STRING) var status: NotificationStatus,
    var sentAt: LocalDateTime?
)
