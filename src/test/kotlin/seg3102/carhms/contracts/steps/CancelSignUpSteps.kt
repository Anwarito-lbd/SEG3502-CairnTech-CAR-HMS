package seg3102.carhms.contracts.steps

import io.cucumber.java.fr.Alors
import io.cucumber.java.fr.Et
import io.cucumber.java.fr.Quand
import io.cucumber.java.fr.Étantdonné
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import seg3102.carhms.application.dtos.queries.CancelSignUpDto
import seg3102.carhms.domain.hike.entities.Hike
import seg3102.carhms.domain.hike.valueobjects.Capacity
import seg3102.carhms.domain.hike.valueobjects.HikeSchedule
import seg3102.carhms.domain.hike.valueobjects.HikeStatus
import seg3102.carhms.domain.hike.valueobjects.MeetingPoint
import seg3102.carhms.domain.hike.valueobjects.RegistrationStatus
import seg3102.carhms.domain.identity.valueobjects.Role
import seg3102.carhms.domain.member.entities.LeaderCertification
import seg3102.carhms.domain.member.valueobjects.SkillLevel
import seg3102.carhms.domain.trail.valueobjects.DifficultyLevel
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

class CancelSignUpSteps(private val world: ContractWorld) {

    @Étantdonné("une randonnée {string} dont la date limite d'inscription est dans {int} jours")
    fun hikeWithDeadlineInDays(title: String, days: Int) {
        val now = LocalDateTime.of(2026, 10, 15, 10, 0)
        world.clock.setDateTime(now)
        val leader = world.createSeedMember(
            "Organisateur $title",
            skillLevel = SkillLevel.ADVANCED,
            certification = LeaderCertification("CERT-CS", LocalDate.of(2026, 1, 1), LocalDate.of(2027, 1, 1), SkillLevel.ADVANCED),
            roles = setOf(Role.HIKER, Role.HIKE_LEADER)
        )
        val trail = world.createSeedTrail("Sentier $title", DifficultyLevel.INTERMEDIATE)
        world.createSeedHike(
            title = title,
            trail = trail,
            leader = leader,
            startDateTime = now.plusDays(days.toLong() + 3),
            registrationDeadline = now.plusDays(days.toLong()),
            capacity = 10
        )
    }

    @Étantdonné("la randonnée est {string} avec {int} places prises")
    fun hikeFullWithSeatsTaken(status: String, seatsTaken: Int) {
        val existing = world.hikeRepository.findById(world.currentHikeId!!)!!
        val trail = world.trailRepository.findById(existing.trailId)!!
        val leader = world.memberRepository.findById(existing.hikeLeaderId)!!
        world.createSeedHike(
            title = existing.title,
            trail = trail,
            leader = leader,
            startDateTime = existing.schedule.startDateTime,
            registrationDeadline = existing.schedule.registrationDeadline,
            capacity = seatsTaken,
            confirmedCount = seatsTaken - 1, // 1 place sera occupée par Alice
            forceStatus = HikeStatus.valueOf(status)
        )
    }

    @Et("le randonneur {string} a une inscription confirmée")
    fun memberHasConfirmedRegistration(name: String) {
        val member = world.createSeedMember(name, skillLevel = SkillLevel.INTERMEDIATE)
        val existing = world.hikeRepository.findById(world.currentHikeId!!)!!
        val regs = existing.registrations.toMutableList()
        val nextOrder = (regs.maxOfOrNull { it.registrationOrder } ?: 0L) + 1L
        regs.add(
            world.registrationFactory.create(
                memberId = member.id,
                registeredAt = LocalDateTime.now(world.clock).minusHours(1),
                registrationOrder = nextOrder,
                initialStatus = RegistrationStatus.CONFIRMED
            )
        )
        val updated = Hike(
            id = existing.id,
            trailId = existing.trailId,
            hikeLeaderId = existing.hikeLeaderId,
            title = existing.title,
            description = existing.description,
            difficulty = existing.difficulty,
            schedule = existing.schedule,
            capacity = existing.capacity,
            meetingPoint = existing.meetingPoint,
            status = HikeStatus.FULL,
            initialRegistrations = regs
        )
        world.hikeRepository.save(updated)
        world.hikesByTitle[updated.title] = updated
    }

    @Et("le randonneur {string} est en position {int} sur la liste d'attente")
    fun memberIsOnWaitlistAtPosition(name: String, @Suppress("UNUSED_PARAMETER") position: Int) {
        val member = world.createSeedMember(name, skillLevel = SkillLevel.INTERMEDIATE)
        val existing = world.hikeRepository.findById(world.currentHikeId!!)!!
        val regs = existing.registrations.toMutableList()
        val nextOrder = (regs.maxOfOrNull { it.registrationOrder } ?: 0L) + 1L
        regs.add(
            world.registrationFactory.create(
                memberId = member.id,
                registeredAt = LocalDateTime.now(world.clock),
                registrationOrder = nextOrder,
                initialStatus = RegistrationStatus.WAITLISTED
            )
        )
        val updated = Hike(
            id = existing.id,
            trailId = existing.trailId,
            hikeLeaderId = existing.hikeLeaderId,
            title = existing.title,
            description = existing.description,
            difficulty = existing.difficulty,
            schedule = existing.schedule,
            capacity = existing.capacity,
            meetingPoint = existing.meetingPoint,
            status = HikeStatus.FULL,
            initialRegistrations = regs
        )
        world.hikeRepository.save(updated)
        world.hikesByTitle[updated.title] = updated
    }

    @Étantdonné("la randonnée était {string} sans aucun randonneur en liste d'attente")
    fun hikeWasFullWithoutWaitlist(status: String) {
        val existing = world.hikeRepository.findById(world.currentHikeId!!)!!
        val trail = world.trailRepository.findById(existing.trailId)!!
        val leader = world.memberRepository.findById(existing.hikeLeaderId)!!
        world.createSeedHike(
            title = existing.title,
            trail = trail,
            leader = leader,
            startDateTime = existing.schedule.startDateTime,
            registrationDeadline = existing.schedule.registrationDeadline,
            capacity = 5,
            confirmedCount = 5,
            waitlistCount = 0,
            forceStatus = HikeStatus.valueOf(status)
        )
    }

    @Et("un randonneur confirmé annule son inscription")
    fun aConfirmedHikerCancels() {
        val hike = world.hikeRepository.findById(world.currentHikeId!!)!!
        val confirmedMemberId = hike.confirmedRegistrations().first().memberId
        world.cancelSignUpUseCase.cancelSignUp(
            CancelSignUpDto(hikerId = confirmedMemberId, hikeId = hike.id)
        )
    }

    @Étantdonné("une randonnée dont la date limite d'inscription est passée")
    fun hikeWithPassedDeadline() {
        val now = LocalDateTime.of(2026, 10, 20, 12, 0)
        world.clock.setDateTime(now)
        val leader = world.createSeedMember(
            "Organisateur Passé",
            skillLevel = SkillLevel.ADVANCED,
            certification = LeaderCertification("CERT-PAST", LocalDate.of(2026, 1, 1), LocalDate.of(2027, 1, 1), SkillLevel.ADVANCED),
            roles = setOf(Role.HIKER, Role.HIKE_LEADER)
        )
        val trail = world.createSeedTrail("Sentier Passé", DifficultyLevel.INTERMEDIATE)
        val member = world.createSeedMember("Randonneur Tardif", skillLevel = SkillLevel.INTERMEDIATE)
        world.currentMemberId = member.id
        val reg = world.registrationFactory.create(
            memberId = member.id,
            registeredAt = now.minusDays(5),
            registrationOrder = 1L,
            initialStatus = RegistrationStatus.CONFIRMED
        )
        val hike = Hike(
            id = UUID.randomUUID(),
            trailId = trail.id,
            hikeLeaderId = leader.id,
            title = "Rando Échue",
            description = "Date limite dépassée",
            difficulty = trail.difficulty,
            schedule = HikeSchedule(
                startDateTime = now.plusDays(2),
                registrationDeadline = now.minusHours(2),
                duration = Duration.ofMinutes(120)
            ),
            capacity = Capacity(10),
            meetingPoint = MeetingPoint(trail.coordinates.latitude, trail.coordinates.longitude),
            status = HikeStatus.OPEN,
            initialRegistrations = listOf(reg)
        )
        world.hikeRepository.save(hike)
        world.currentHikeId = hike.id
    }

    @Quand("Alice annule son inscription")
    fun aliceCancels() {
        val alice = world.membersByName["Alice"]!!
        world.cancelSignUpUseCase.cancelSignUp(
            CancelSignUpDto(hikerId = alice.id, hikeId = world.currentHikeId!!)
        )
    }

    @Quand("un randonneur tente d'annuler son inscription")
    fun hikerTriesToCancel() {
        world.captureDomainError {
            world.cancelSignUpUseCase.cancelSignUp(
                CancelSignUpDto(hikerId = world.currentMemberId!!, hikeId = world.currentHikeId!!)
            )
        }
    }

    @Alors("l'inscription d'Alice passe au statut {string}")
    fun aliceRegistrationHasStatus(expectedStatus: String) {
        val alice = world.membersByName["Alice"]!!
        val hike = world.hikeRepository.findById(world.currentHikeId!!)!!
        val reg = hike.registrations.first { it.memberId == alice.id }
        assertEquals(RegistrationStatus.valueOf(expectedStatus), reg.status)
    }

    @Et("l'inscription de Bob passe automatiquement au statut {string}")
    fun bobRegistrationPromoted(expectedStatus: String) {
        val bob = world.membersByName["Bob"]!!
        val hike = world.hikeRepository.findById(world.currentHikeId!!)!!
        val reg = hike.registrations.first { it.memberId == bob.id }
        assertEquals(RegistrationStatus.valueOf(expectedStatus), reg.status)
    }

    @Et("Bob reçoit un courriel notifiant sa confirmation automatique")
    fun bobReceivesPromotionEmail() {
        val bob = world.membersByName["Bob"]!!
        assertTrue(
            world.emailService.sentEmails.any {
                it.recipientEmail == bob.email &&
                    (it.subject.contains("repêchage", ignoreCase = true) ||
                        it.subject.contains("Confirmation", ignoreCase = true))
            },
            "Bob devait recevoir un courriel de confirmation automatique."
        )
    }

    @Et("la randonnée conserve son statut {string}")
    fun hikeKeepsStatus(expectedStatus: String) {
        val hike = world.hikeRepository.findById(world.currentHikeId!!)!!
        assertEquals(HikeStatus.valueOf(expectedStatus), hike.status)
    }

    @Alors("le statut de la randonnée redevient {string}")
    fun hikeBecomesOpenAgain(expectedStatus: String) {
        val hike = world.hikeRepository.findById(world.currentHikeId!!)!!
        assertEquals(HikeStatus.valueOf(expectedStatus), hike.status)
    }

    @Et("{int} place devient disponible pour d'autres membres")
    fun seatsBecomeAvailable(expectedSeats: Int) {
        val hike = world.hikeRepository.findById(world.currentHikeId!!)!!
        assertEquals(expectedSeats, hike.getAvailablePlaces())
    }

    @Alors("le système refuse l'annulation car la randonnée est fermée")
    fun cancelRefusedBecauseClosed() {
        assertNotNull(world.lastDomainError, "Une erreur métier de refus d'annulation était attendue.")
        assertTrue(world.lastDomainError!!.message!!.contains("fermée", ignoreCase = true))
    }
}
