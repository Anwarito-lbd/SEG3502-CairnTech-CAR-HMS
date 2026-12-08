package seg3102.carhms.infrastructure.config

import org.slf4j.LoggerFactory
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.stereotype.Component
import seg3102.carhms.application.services.PasswordHasher
import seg3102.carhms.application.usecases.SyncNccTrails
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
import seg3102.carhms.domain.member.valueobjects.LiabilityWaiver
import seg3102.carhms.domain.member.valueobjects.MembershipStatus
import seg3102.carhms.domain.member.valueobjects.SkillLevel
import seg3102.carhms.domain.trail.repositories.TrailRepository
import java.time.Clock
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

/**
 * Initialise de manière idempotente le catalogue CCN et un jeu de données de démonstration
 * complet couvrant l'ensemble des 12 cas d'utilisation (dates relatives à la date du jour).
 */
@Component
class DemoDataSeeder(
    private val syncNccTrails: SyncNccTrails,
    private val trailRepository: TrailRepository,
    private val memberRepository: MemberRepository,
    private val accountRepository: AccountRepository,
    private val invitationRepository: InvitationRepository,
    private val hikeRepository: HikeRepository,
    private val passwordHasher: PasswordHasher,
    private val clock: Clock
) : ApplicationRunner {

    private val logger = LoggerFactory.getLogger(DemoDataSeeder::class.java)

    override fun run(args: ApplicationArguments?) {
        val syncedTrails = syncNccTrails.syncTrails()
        logger.info("[SEED] {} sentiers CCN synchronisés en base de données.", syncedTrails)

        if (accountRepository.findAll().isNotEmpty()) {
            logger.info("[SEED] Données de démonstration déjà présentes — initialisation ignorée.")
            return
        }

        val now = LocalDateTime.now(clock)
        val today = now.toLocalDate()

        // 1. Comptes de test documentés dans README.md
        val admin = createMemberAndAccount(
            firstName = "Ava",
            lastName = "Kami",
            email = "admin@cairn.ca",
            rawPassword = "Admin2026!",
            phone = "613-555-0101",
            address = Address("100 Promenade Sussex", "Ottawa", "ON", "K1N 1K1"),
            birthDate = LocalDate.of(1982, 4, 15),
            emergency = EmergencyContact("Rio Valden", "613-555-0102"),
            skillLevel = SkillLevel.EXPERT,
            roles = setOf(Role.HIKER, Role.HIKE_LEADER, Role.ADMIN),
            certification = LeaderCertification(
                certificationNumber = "CERT-CAIRN-ADMIN-01",
                issuedAt = today.minusMonths(6),
                expiresAt = today.plusYears(2),
                maximumLevel = SkillLevel.EXPERT
            ),
            now = now
        )

        val organizer = createMemberAndAccount(
            firstName = "Éric",
            lastName = "Tremblay",
            email = "organisateur@cairn.ca",
            rawPassword = "Orga2026!",
            phone = "819-555-0201",
            address = Address("45 Chemin de la Montagne", "Chelsea", "QC", "J9B 1A1"),
            birthDate = LocalDate.of(1988, 9, 22),
            emergency = EmergencyContact("Claire Tremblay", "819-555-0202"),
            skillLevel = SkillLevel.ADVANCED,
            roles = setOf(Role.HIKER, Role.HIKE_LEADER),
            certification = LeaderCertification(
                certificationNumber = "CERT-CAIRN-2026-042",
                issuedAt = today.minusMonths(4),
                expiresAt = today.plusYears(1),
                maximumLevel = SkillLevel.ADVANCED,
                approvedBy = admin.id
            ),
            now = now
        )

        val expiredOrganizer = createMemberAndAccount(
            firstName = "Luc",
            lastName = "Bouchard",
            email = "chef.expire@cairn.ca",
            rawPassword = "Orga2026!",
            phone = "819-555-0299",
            address = Address("12 Rue Principale", "Gatineau", "QC", "J8X 2J4"),
            birthDate = LocalDate.of(1985, 6, 10),
            emergency = EmergencyContact("Sophie Bouchard", "819-555-0298"),
            skillLevel = SkillLevel.INTERMEDIATE,
            roles = setOf(Role.HIKER, Role.HIKE_LEADER),
            certification = LeaderCertification(
                certificationNumber = "CERT-CAIRN-EXPIRED-09",
                issuedAt = today.minusYears(1),
                expiresAt = today.minusDays(2),
                maximumLevel = SkillLevel.INTERMEDIATE,
                approvedBy = admin.id
            ),
            now = now
        )

        val alice = createMemberAndAccount(
            firstName = "Alice",
            lastName = "Dupont",
            email = "randonneur@cairn.ca",
            rawPassword = "Hiker2026!",
            phone = "613-555-0301",
            address = Address("75 Rue Laurier Est", "Ottawa", "ON", "K1N 6N5"),
            birthDate = LocalDate.of(1998, 5, 12),
            emergency = EmergencyContact("Marc Dupont", "613-555-0302"),
            skillLevel = SkillLevel.BEGINNER,
            roles = setOf(Role.HIKER),
            certification = null,
            now = now
        )

        val bob = createMemberAndAccount(
            firstName = "Bob",
            lastName = "Martin",
            email = "bob@cairn.ca",
            rawPassword = "Hiker2026!",
            phone = "613-555-0303",
            address = Address("210 Rue Bank", "Ottawa", "ON", "K2P 1W8"),
            birthDate = LocalDate.of(1994, 11, 3),
            emergency = EmergencyContact("Julie Martin", "613-555-0304"),
            skillLevel = SkillLevel.INTERMEDIATE,
            roles = setOf(Role.HIKER),
            certification = null,
            now = now
        )

        val chloe = createMemberAndAccount(
            firstName = "Chloé",
            lastName = "Lavoie",
            email = "chloe@cairn.ca",
            rawPassword = "Hiker2026!",
            phone = "819-555-0305",
            address = Address("88 Boulevard Saint-Joseph", "Gatineau", "QC", "J8Y 3W4"),
            birthDate = LocalDate.of(1996, 2, 18),
            emergency = EmergencyContact("Paul Lavoie", "819-555-0306"),
            skillLevel = SkillLevel.ADVANCED,
            roles = setOf(Role.HIKER),
            certification = null,
            now = now
        )

        // 2. Codes d'invitation prêts pour tester UC06 (majeur et mineur)
        val invitations = listOf(
            InvitationCode(UUID.randomUUID(), "CAIRN-2026-NEW1", "nouveau.membre@cairn.ca", now.minusDays(2), false),
            InvitationCode(UUID.randomUUID(), "CAIRN-2026-NEW2", "sophie.roy@cairn.ca", now.minusDays(1), false),
            InvitationCode(UUID.randomUUID(), "CAIRN-2026-MINOR", "leo.mineur@cairn.ca", now.minusDays(1), false)
        )
        invitations.forEach { invitationRepository.save(it) }

        // 3. Randonnées de démonstration couvrant tous les UC (UC01 à UC12)
        val loups = trailRepository.findByNccId("NCC-GP-62")!!
        val pink = trailRepository.findByNccId("NCC-GP-PL")!!
        val skyline = trailRepository.findByNccId("NCC-GP-SK")!!
        val merBleue = trailRepository.findByNccId("NCC-GB-MB")!!
        val carbide = trailRepository.findByNccId("NCC-GP-CW")!!

        // H1 : Randonnée OPEN (capacité 2, 1 place restante) — idéale pour tester UC03 (FULL + liste d'attente) & UC04
        val hike1Start = today.plusDays(10).atTime(9, 30)
        hikeRepository.save(
            Hike(
                id = UUID.randomUUID(),
                trailId = loups.id,
                hikeLeaderId = organizer.id,
                title = "Sentier des Loups — Belvédère panoramique",
                description = "Boucle sportive avec vue imprenable sur la vallée de l'Outaouais. Apportez 2 L d'eau et des bottes imperméables.",
                difficulty = loups.difficulty,
                schedule = HikeSchedule(
                    startDateTime = hike1Start,
                    registrationDeadline = today.plusDays(7).atTime(18, 0),
                    duration = Duration.ofMinutes(180)
                ),
                capacity = Capacity(2),
                meetingPoint = MeetingPoint(45.5190, -75.9508),
                status = HikeStatus.OPEN,
                initialRegistrations = listOf(
                    Registration(UUID.randomUUID(), bob.id, now.minusHours(12), 1L, RegistrationStatus.CONFIRMED)
                )
            )
        )

        // H2 : Randonnée OPEN accessible aux débutants (Lac Pink)
        val hike2Start = today.plusDays(6).atTime(10, 0)
        hikeRepository.save(
            Hike(
                id = UUID.randomUUID(),
                trailId = pink.id,
                hikeLeaderId = organizer.id,
                title = "Matinée découverte au Lac-Pink",
                description = "Sortie conviviale autour du lac méromictique. Ouverte à tous les membres actifs.",
                difficulty = pink.difficulty,
                schedule = HikeSchedule(
                    startDateTime = hike2Start,
                    registrationDeadline = today.plusDays(4).atTime(18, 0),
                    duration = Duration.ofMinutes(90)
                ),
                capacity = Capacity(12),
                meetingPoint = MeetingPoint(45.4685, -75.8108),
                status = HikeStatus.OPEN,
                initialRegistrations = listOf(
                    Registration(UUID.randomUUID(), alice.id, now.minusDays(1), 1L, RegistrationStatus.CONFIRMED),
                    Registration(UUID.randomUUID(), chloe.id, now.minusHours(5), 2L, RegistrationStatus.CONFIRMED)
                )
            )
        )

        // H3 : Randonnée ADVANCED (Skyline) — démontre filtrage D <= L + 1 (masquée pour débutant) & UC08 annulation
        val hike3Start = today.plusDays(12).atTime(8, 30)
        hikeRepository.save(
            Hike(
                id = UUID.randomUUID(),
                trailId = skyline.id,
                hikeLeaderId = organizer.id,
                title = "Crête Skyline — Défi dénivelé",
                description = "Parcours technique de crête réservé aux randonneurs intermédiaires et avancés.",
                difficulty = skyline.difficulty,
                schedule = HikeSchedule(
                    startDateTime = hike3Start,
                    registrationDeadline = today.plusDays(9).atTime(20, 0),
                    duration = Duration.ofMinutes(210)
                ),
                capacity = Capacity(8),
                meetingPoint = MeetingPoint(45.4869, -75.8460),
                status = HikeStatus.OPEN,
                initialRegistrations = listOf(
                    Registration(UUID.randomUUID(), chloe.id, now.minusHours(4), 1L, RegistrationStatus.CONFIRMED)
                )
            )
        )

        // H4 : Randonnée FULL dont la date limite est déjà échue (hier) — prête pour tester UC02 Fermer une randonnée immédiatement!
        val hike4Start = today.plusDays(3).atTime(9, 0)
        hikeRepository.save(
            Hike(
                id = UUID.randomUUID(),
                trailId = merBleue.id,
                hikeLeaderId = organizer.id,
                title = "Tourbière de la Mer Bleue (échéance atteinte — UC02)",
                description = "Sortie d'observation sur le trottoir de bois. Date limite échue, prête pour démonstration de fermeture UC02 et expiration de liste d'attente.",
                difficulty = merBleue.difficulty,
                schedule = HikeSchedule(
                    startDateTime = hike4Start,
                    registrationDeadline = now.minusHours(4),
                    duration = Duration.ofMinutes(120)
                ),
                capacity = Capacity(1),
                meetingPoint = MeetingPoint(45.3948, -75.5122),
                status = HikeStatus.FULL,
                initialRegistrations = listOf(
                    Registration(UUID.randomUUID(), alice.id, now.minusDays(2), 1L, RegistrationStatus.CONFIRMED),
                    Registration(UUID.randomUUID(), bob.id, now.minusDays(1), 2L, RegistrationStatus.WAITLISTED)
                )
            )
        )

        // H5 : Randonnée CLOSED prévue DEMAIN (J-1) avec chef valide — prête pour tester UC09 Envoyer un rappel (météo live ou panne météo)!
        val hike5Start = today.plusDays(1).atTime(9, 0)
        hikeRepository.save(
            Hike(
                id = UUID.randomUUID(),
                trailId = loups.id,
                hikeLeaderId = organizer.id,
                title = "Sortie de demain — Sentier des Loups (J-1 UC09)",
                description = "Randonnée fermée prévue demain : prête pour démonstration du rappel J-1 (UC09) et du comportement météo.",
                difficulty = loups.difficulty,
                schedule = HikeSchedule(
                    startDateTime = hike5Start,
                    registrationDeadline = now.minusDays(1),
                    duration = Duration.ofMinutes(150)
                ),
                capacity = Capacity(10),
                meetingPoint = MeetingPoint(45.5186, -75.9502),
                status = HikeStatus.CLOSED,
                closedBy = "SYSTEM_SCHEDULER",
                initialRegistrations = listOf(
                    Registration(UUID.randomUUID(), alice.id, now.minusDays(3), 1L, RegistrationStatus.CONFIRMED),
                    Registration(UUID.randomUUID(), bob.id, now.minusDays(2), 2L, RegistrationStatus.CONFIRMED)
                )
            )
        )

        // H6 : Randonnée CLOSED prévue DEMAIN avec chef à certification EXPIRÉE — démontre H07 SUSPENDED_NO_LEADER + alerte admin
        hikeRepository.save(
            Hike(
                id = UUID.randomUUID(),
                trailId = carbide.id,
                hikeLeaderId = expiredOrganizer.id,
                title = "Ruines Carbide-Willson (certification chef expirée — H07)",
                description = "Randonnée prévue demain dont la certification du chef a expiré : le rappel J-1 suspend la sortie et alerte l'administrateur.",
                difficulty = carbide.difficulty,
                schedule = HikeSchedule(
                    startDateTime = today.plusDays(1).atTime(13, 30),
                    registrationDeadline = now.minusDays(1),
                    duration = Duration.ofMinutes(120)
                ),
                capacity = Capacity(8),
                meetingPoint = MeetingPoint(45.5240, -75.9012),
                status = HikeStatus.CLOSED,
                closedBy = "SYSTEM_SCHEDULER",
                initialRegistrations = listOf(
                    Registration(UUID.randomUUID(), chloe.id, now.minusDays(3), 1L, RegistrationStatus.CONFIRMED)
                )
            )
        )

        // H7 : Randonnée historique annulée sur Sentier des Loups — enrichit le rapport UC12
        hikeRepository.save(
            Hike(
                id = UUID.randomUUID(),
                trailId = loups.id,
                hikeLeaderId = organizer.id,
                title = "Sentier des Loups — Sortie précédente annulée",
                description = "Annulée en raison d'un verglas important sur le parcours.",
                difficulty = loups.difficulty,
                schedule = HikeSchedule(
                    startDateTime = today.plusDays(2).atTime(8, 0),
                    registrationDeadline = today.minusDays(1).atTime(18, 0),
                    duration = Duration.ofMinutes(180)
                ),
                capacity = Capacity(10),
                meetingPoint = MeetingPoint(45.5186, -75.9502),
                status = HikeStatus.CANCELLED,
                cancelledById = organizer.id,
                cancellationReason = CancellationReason("Verglas important annoncé sur les rochers du belvédère.")
            )
        )

        logger.info("[SEED] Comptes de test, 3 codes d'invitation et 7 randonnées de démonstration initialisés.")
    }

    private fun createMemberAndAccount(
        firstName: String,
        lastName: String,
        email: String,
        rawPassword: String,
        phone: String,
        address: Address,
        birthDate: LocalDate,
        emergency: EmergencyContact,
        skillLevel: SkillLevel,
        roles: Set<Role>,
        certification: LeaderCertification?,
        now: LocalDateTime
    ): Member {
        val member = Member(
            id = UUID.randomUUID(),
            firstName = firstName,
            lastName = lastName,
            birthDate = birthDate,
            email = email,
            phone = phone,
            address = address,
            emergencyContact = emergency,
            legalGuardian = null,
            liabilityWaiver = LiabilityWaiver(now.minusMonths(2)),
            status = MembershipStatus.ACTIVE,
            skillLevel = skillLevel,
            leaderCertification = certification
        )
        memberRepository.save(member)

        val account = Account(
            id = UUID.randomUUID(),
            memberId = member.id,
            email = email,
            passwordHash = PasswordHash(passwordHasher.encode(rawPassword)),
            active = true,
            initialRoles = roles
        )
        accountRepository.save(account)
        return member
    }
}
