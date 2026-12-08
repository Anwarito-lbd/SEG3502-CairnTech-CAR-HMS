package seg3102.carhms.infrastructure.persistence.entities

import jakarta.persistence.CascadeType
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.OneToMany
import jakarta.persistence.OrderBy
import jakarta.persistence.Table
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

@Entity
@Table(name = "trails")
class TrailJpaEntity(
    @Id
    var id: UUID = UUID.randomUUID(),

    @Column(nullable = false, unique = true)
    var nccId: String = "",

    @Column(nullable = false)
    var name: String = "",

    @Column(nullable = false)
    var difficulty: String = "BEGINNER",

    @Column(nullable = false)
    var surface: String = "NATURAL",

    @Column(nullable = false)
    var hikingAllowed: Boolean = true,

    @Column(nullable = false, length = 500)
    var openingSeasonsSerialized: String = "01-01..12-31",

    @Column(nullable = false)
    var latitude: Double = 0.0,

    @Column(nullable = false)
    var longitude: Double = 0.0,

    @Column(length = 4000)
    var routePointsJson: String = "[]",

    @Column(length = 500)
    var parkingDescription: String? = null,

    @Column(nullable = false)
    var sector: String = "Parc de la Gatineau",

    @Column(nullable = false)
    var trailType: String = "Sentier"
)

@Entity
@Table(name = "members")
class MemberJpaEntity(
    @Id
    var id: UUID = UUID.randomUUID(),

    @Column(nullable = false)
    var firstName: String = "",

    @Column(nullable = false)
    var lastName: String = "",

    @Column(nullable = false)
    var birthDate: LocalDate = LocalDate.of(1990, 1, 1),

    @Column(nullable = false, unique = true)
    var email: String = "",

    @Column(nullable = false)
    var phone: String = "",

    @Column(nullable = false)
    var addressStreet: String = "",

    @Column(nullable = false)
    var addressCity: String = "Ottawa",

    @Column(nullable = false)
    var addressProvince: String = "ON",

    @Column(nullable = false)
    var addressPostalCode: String = "",

    @Column(nullable = false)
    var emergencyContactName: String = "",

    @Column(nullable = false)
    var emergencyContactPhone: String = "",

    var legalGuardianName: String? = null,

    @Column(nullable = false)
    var waiverAcceptedAt: LocalDateTime = LocalDateTime.now(),

    @Column(nullable = false)
    var status: String = "ACTIVE",

    @Column(nullable = false)
    var skillLevel: String = "BEGINNER",

    var certNumber: String? = null,
    var certIssuedAt: LocalDate? = null,
    var certExpiresAt: LocalDate? = null,
    var certMaxLevel: String? = null,
    var certApprovedBy: UUID? = null
)

@Entity
@Table(name = "accounts")
class AccountJpaEntity(
    @Id
    var id: UUID = UUID.randomUUID(),

    @Column(nullable = false, unique = true)
    var memberId: UUID = UUID.randomUUID(),

    @Column(nullable = false, unique = true)
    var email: String = "",

    @Column(nullable = false, length = 255)
    var passwordHash: String = "",

    @Column(nullable = false)
    var active: Boolean = true,

    @Column(nullable = false, length = 255)
    var rolesCsv: String = "HIKER"
)

@Entity
@Table(name = "invitation_codes")
class InvitationCodeJpaEntity(
    @Id
    var id: UUID = UUID.randomUUID(),

    @Column(nullable = false, unique = true)
    var code: String = "",

    @Column(nullable = false)
    var email: String = "",

    @Column(nullable = false)
    var issuedAt: LocalDateTime = LocalDateTime.now(),

    @Column(nullable = false)
    var used: Boolean = false
)

@Entity
@Table(name = "hikes")
class HikeJpaEntity(
    @Id
    var id: UUID = UUID.randomUUID(),

    @Column(nullable = false)
    var trailId: UUID = UUID.randomUUID(),

    @Column(nullable = false)
    var hikeLeaderId: UUID = UUID.randomUUID(),

    @Column(nullable = false)
    var title: String = "",

    @Column(nullable = false, length = 2000)
    var description: String = "",

    @Column(nullable = false)
    var difficulty: String = "BEGINNER",

    @Column(nullable = false)
    var startDateTime: LocalDateTime = LocalDateTime.now(),

    @Column(nullable = false)
    var registrationDeadline: LocalDateTime = LocalDateTime.now(),

    @Column(nullable = false)
    var durationMinutes: Long = 120,

    @Column(nullable = false)
    var maximumParticipants: Int = 10,

    @Column(nullable = false)
    var meetingLatitude: Double = 0.0,

    @Column(nullable = false)
    var meetingLongitude: Double = 0.0,

    @Column(nullable = false)
    var status: String = "OPEN",

    var closedBy: String? = null,
    var cancelledById: UUID? = null,

    @Column(length = 1000)
    var cancellationReason: String? = null,

    var reminderSentAt: LocalDateTime? = null,

    @OneToMany(mappedBy = "hike", cascade = [CascadeType.ALL], orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("registrationOrder ASC")
    var registrations: MutableList<RegistrationJpaEntity> = mutableListOf()
)

@Entity
@Table(name = "registrations")
class RegistrationJpaEntity(
    @Id
    var id: UUID = UUID.randomUUID(),

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "hike_id", nullable = false)
    var hike: HikeJpaEntity? = null,

    @Column(nullable = false)
    var memberId: UUID = UUID.randomUUID(),

    @Column(nullable = false)
    var registeredAt: LocalDateTime = LocalDateTime.now(),

    @Column(nullable = false)
    var registrationOrder: Long = 1L,

    @Column(nullable = false)
    var status: String = "CONFIRMED"
)

@Entity
@Table(name = "notifications")
class NotificationJpaEntity(
    @Id
    var id: UUID = UUID.randomUUID(),

    @Column(nullable = false)
    var recipientId: UUID = UUID.randomUUID(),

    var hikeId: UUID? = null,

    @Column(nullable = false)
    var type: String = "REGISTRATION_CONFIRMED",

    @Column(nullable = false)
    var recipientEmail: String = "",

    @Column(nullable = false, length = 500)
    var subject: String = "",

    @Column(nullable = false, length = 4000)
    var body: String = "",

    var forecastAt: LocalDateTime? = null,
    var rainExpected: Boolean? = null,
    var snowExpected: Boolean? = null,

    @Column(length = 500)
    var forecastSummary: String? = null,

    @Column(nullable = false)
    var createdAt: LocalDateTime = LocalDateTime.now(),

    @Column(nullable = false)
    var status: String = "PENDING",

    var sentAt: LocalDateTime? = null
)
