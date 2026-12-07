package seg3102.carhms.infrastructure.seed

import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.context.event.ApplicationReadyEvent
import org.springframework.context.event.EventListener
import org.springframework.stereotype.Component
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.support.TransactionTemplate
import seg3102.carhms.application.dtos.queries.CreateHikeDto
import seg3102.carhms.application.dtos.queries.RegisterCertificationDto
import seg3102.carhms.application.dtos.queries.RegisterHikerDto
import seg3102.carhms.application.dtos.queries.SignUpForHikeDto
import seg3102.carhms.application.services.PasswordHasher
import seg3102.carhms.application.usecases.CreateHike
import seg3102.carhms.application.usecases.RegisterHiker
import seg3102.carhms.application.usecases.SignUpForHike
import seg3102.carhms.application.usecases.UpdateHiker
import seg3102.carhms.domain.identity.factories.AccountFactory
import seg3102.carhms.domain.identity.factories.InvitationCodeFactory
import seg3102.carhms.domain.identity.repositories.AccountRepository
import seg3102.carhms.domain.identity.repositories.InvitationRepository
import seg3102.carhms.domain.identity.valueobjects.PasswordHash
import seg3102.carhms.domain.identity.valueobjects.Role
import seg3102.carhms.domain.member.factories.MemberFactory
import seg3102.carhms.domain.member.repositories.MemberRepository
import seg3102.carhms.domain.member.valueobjects.Address
import seg3102.carhms.domain.member.valueobjects.EmergencyContact
import seg3102.carhms.domain.member.valueobjects.LiabilityWaiver
import seg3102.carhms.domain.member.valueobjects.SkillLevel
import seg3102.carhms.domain.trail.factories.TrailFactory
import seg3102.carhms.domain.trail.repositories.TrailRepository
import seg3102.carhms.domain.trail.valueobjects.ParkingInformation
import seg3102.carhms.infrastructure.external.NccTrailDataset
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.UUID

/**
 * Données de démonstration (comptes de test du README, codes d'invitation, sentiers CCN, randonnées).
 *
 * 1. Réplication des sentiers CCN dans la base (idempotent, à chaque démarrage).
 * 2. Au premier démarrage seulement (aucun compte en base) : amorçage de l'administrateur — aucun cas
 *    d'utilisation ne crée d'administrateur, il est donc créé avec les fabriques et dépôts du domaine —,
 *    puis tout le reste passe par les commandes de la couche application (inscriptions, certification,
 *    création de randonnées, inscriptions aux randonnées).
 */
@Component
class DemoDataSeeder(
    private val dataset: NccTrailDataset,
    private val trailFactory: TrailFactory,
    private val trailRepository: TrailRepository,
    private val memberFactory: MemberFactory,
    private val memberRepository: MemberRepository,
    private val accountFactory: AccountFactory,
    private val accountRepository: AccountRepository,
    private val invitationCodeFactory: InvitationCodeFactory,
    private val invitationRepository: InvitationRepository,
    private val passwordHasher: PasswordHasher,
    private val registerHiker: RegisterHiker,
    private val updateHiker: UpdateHiker,
    private val createHike: CreateHike,
    private val signUpForHike: SignUpForHike,
    private val clock: Clock,
    transactionManager: PlatformTransactionManager,
    @Value("\${carhms.seed.enabled:true}") private val enabled: Boolean
) {
    private val log = LoggerFactory.getLogger(javaClass)
    private val tx = TransactionTemplate(transactionManager)

    @EventListener(ApplicationReadyEvent::class)
    fun seed() {
        tx.executeWithoutResult { replicateNccTrails() }
        if (!enabled) return
        val firstStart = tx.execute { accountRepository.findAll().isEmpty() } == true
        if (!firstStart) {
            log.info("Données de démonstration déjà présentes : amorçage ignoré.")
            return
        }
        val adminId = tx.execute { bootstrapAdministrator() }!!
        tx.executeWithoutResult { issueInvitationCodes() }
        seedMembersAndHikes(adminId)
        log.info("Données de démonstration créées (voir README pour les comptes de test).")
    }

    private fun replicateNccTrails() {
        var added = 0
        for (ncc in dataset.trails) {
            if (trailRepository.findByNccId(ncc.nccId) != null) continue
            trailRepository.save(
                trailFactory.create(
                    nccId = ncc.nccId,
                    name = ncc.name,
                    difficulty = ncc.difficulty,
                    surface = ncc.surface,
                    hikingAllowed = ncc.hikingAllowed,
                    openingSeasons = ncc.seasons,
                    coordinates = ncc.start,
                    parkingInformation = if (ncc.hasParking) ParkingInformation("Stationnement CCN disponible") else null
                )
            )
            added++
        }
        log.info("Sentiers CCN : {} répliqué(s), {} au total.", added, dataset.trails.size)
    }

    private fun bootstrapAdministrator(): UUID {
        val admin = memberFactory.create(
            firstName = "Alice",
            lastName = "Admin",
            birthDate = LocalDate.of(1985, 4, 12),
            email = ADMIN_EMAIL,
            phone = "613-555-0100",
            address = Address("100 rue Laurier", "Gatineau", "QC", "J8X 3V8"),
            emergencyContact = EmergencyContact("Bureau du club", "613-555-0199"),
            legalGuardian = null,
            liabilityWaiver = LiabilityWaiver(LocalDateTime.now(clock)),
            skillLevel = SkillLevel.EXPERT
        )
        memberRepository.save(admin)
        val account = accountFactory.create(
            memberId = admin.id,
            email = ADMIN_EMAIL,
            passwordHash = PasswordHash(passwordHasher.hash(ADMIN_PASSWORD)),
            roles = setOf(Role.ADMIN)
        )
        account.activate()
        accountRepository.save(account)
        return admin.id
    }

    private fun issueInvitationCodes() {
        val now = LocalDateTime.now(clock)
        INVITATIONS.forEach { (code, email) ->
            if (invitationRepository.findByCode(code) == null) {
                invitationRepository.save(invitationCodeFactory.create(code, email, now))
            }
        }
    }

    private fun seedMembersAndHikes(adminId: UUID) {
        val organizerId = register("CAIRN-ORG-2026", ORGANIZER_EMAIL, ORGANIZER_PASSWORD, "Olivier", "Organisateur", SkillLevel.ADVANCED)
        val alexId = register("CAIRN-RAND-2026", HIKER_EMAIL, HIKER_PASSWORD, "Alex", "Randonneur", SkillLevel.INTERMEDIATE)
        val camilleId = register("CAIRN-RAND2-2026", HIKER2_EMAIL, HIKER_PASSWORD, "Camille", "Tremblay", SkillLevel.BEGINNER)

        val today = LocalDate.now(clock)
        updateHiker.registerLeaderCertification(
            RegisterCertificationDto(
                hikerId = organizerId,
                certificateNumber = "CERT-CAIRN-001",
                issueDate = today.minusYears(1),
                expirationDate = today.plusYears(3),
                maxOrganizerLevel = SkillLevel.ADVANCED,
                approvedBy = adminId
            )
        )

        val now = LocalDateTime.now(clock)
        // Randonnée de demain : permet de démontrer UC09 Envoyer un rappel (J-1) le jour de l'amorçage
        val tomorrowStart = today.plusDays(1).atTime(LocalTime.of(10, 0))
        val tomorrowHike = createHike.createHike(
            CreateHikeDto(
                organizerId = organizerId,
                trailId = "ncc-belvedere-champlain",
                title = "Lever du jour au Belvédère Champlain",
                description = "Courte sortie facile avec vue sur la vallée de l'Outaouais.",
                startDateTime = tomorrowStart,
                plannedDurationMinutes = 120,
                registrationDeadline = tomorrowStart.minusHours(2),
                capacity = 8
            )
        )
        signUp(alexId, tomorrowHike)
        signUp(camilleId, tomorrowHike)

        // Date limite très proche : permet de démontrer UC02 Fermer une randonnée et l'expiration de la liste d'attente
        val closingStart = today.plusDays(3).atTime(LocalTime.of(9, 30))
        val closingHike = createHike.createHike(
            CreateHikeDto(
                organizerId = organizerId,
                trailId = "ncc-lauriault",
                title = "Sentier Lauriault (inscriptions bientôt closes)",
                description = "Une seule place : le second inscrit est placé en liste d'attente.",
                startDateTime = closingStart,
                plannedDurationMinutes = 150,
                registrationDeadline = now.plusMinutes(2),
                capacity = 1
            )
        )
        signUp(alexId, closingHike)
        signUp(camilleId, closingHike)

        val loupsStart = today.plusDays(7).atTime(LocalTime.of(9, 0))
        val loupsHike = createHike.createHike(
            CreateHikeDto(
                organizerId = organizerId,
                trailId = "ncc-des-loups",
                title = "Sentier des Loups en raquettes",
                description = "Sortie difficile ; niveau intermédiaire minimum.",
                startDateTime = loupsStart,
                plannedDurationMinutes = 240,
                registrationDeadline = loupsStart.minusDays(2),
                capacity = 12
            )
        )
        signUp(alexId, loupsHike)

        // Bonus carte : point de rassemblement choisi (stationnement P6) plutôt que le départ du sentier
        val leamyStart = today.plusDays(10).atTime(LocalTime.of(13, 0))
        createHike.createHike(
            CreateHikeDto(
                organizerId = organizerId,
                trailId = "ncc-ruisseau-leamy",
                title = "Balade du Ruisseau-Leamy",
                description = "Balade familiale ; rendez-vous au stationnement indiqué sur la carte.",
                startDateTime = leamyStart,
                plannedDurationMinutes = 90,
                registrationDeadline = leamyStart.minusDays(3),
                capacity = 15,
                meetingPointLatitude = 45.4462,
                meetingPointLongitude = -75.7412
            )
        )
    }

    private fun register(code: String, email: String, password: String, first: String, last: String, level: SkillLevel): UUID =
        registerHiker.registerHiker(
            RegisterHikerDto(
                invitationCode = code,
                email = email,
                firstName = first,
                lastName = last,
                phone = "613-555-01${(10..99).random()}",
                homeAddress = "200 rue Elgin, Ottawa, ON, K1P 1L5",
                dateOfBirth = LocalDate.of(1998, 6, 1),
                emergencyContactName = "Contact de $first",
                emergencyContactPhone = "613-555-0177",
                skillLevel = level,
                liabilityWaiverAccepted = true,
                password = password
            )
        )

    private fun signUp(memberId: UUID, hikeId: UUID) {
        signUpForHike.signUpForHike(SignUpForHikeDto(hikerId = memberId, hikeId = hikeId))
    }

    companion object {
        // Comptes de démonstration documentés dans le README (environnement de test uniquement)
        const val ADMIN_EMAIL = "admin@cairn.ca"
        const val ADMIN_PASSWORD = "Admin2026!"
        const val ORGANIZER_EMAIL = "organisateur@cairn.ca"
        const val ORGANIZER_PASSWORD = "Organisateur2026!"
        const val HIKER_EMAIL = "randonneur@cairn.ca"
        const val HIKER2_EMAIL = "camille@cairn.ca"
        const val HIKER_PASSWORD = "Randonneur2026!"

        /** Codes d'invitation : chacun est lié à un courriel (règle du domaine identity). */
        val INVITATIONS = linkedMapOf(
            "CAIRN-ORG-2026" to ORGANIZER_EMAIL,
            "CAIRN-RAND-2026" to HIKER_EMAIL,
            "CAIRN-RAND2-2026" to HIKER2_EMAIL,
            "CAIRN-DEMO-01" to "nouveau1@cairn.ca",
            "CAIRN-DEMO-02" to "nouveau2@cairn.ca",
            "CAIRN-DEMO-03" to "nouveau3@cairn.ca",
            "CAIRN-MINEUR-01" to "jeune@cairn.ca"
        )
    }
}
