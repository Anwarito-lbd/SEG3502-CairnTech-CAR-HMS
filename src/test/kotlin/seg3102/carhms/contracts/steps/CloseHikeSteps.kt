package seg3102.carhms.contracts.steps

import io.cucumber.java.fr.Alors
import io.cucumber.java.fr.Et
import io.cucumber.java.fr.Quand
import io.cucumber.java.fr.Étantdonné
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import seg3102.carhms.application.dtos.queries.CancelSignUpDto
import seg3102.carhms.application.dtos.queries.CloseHikeDto
import seg3102.carhms.application.dtos.queries.SignUpForHikeDto
import seg3102.carhms.domain.common.DomainException
import seg3102.carhms.domain.hike.valueobjects.HikeStatus
import seg3102.carhms.domain.hike.valueobjects.RegistrationStatus
import seg3102.carhms.domain.identity.valueobjects.Role
import seg3102.carhms.domain.member.entities.LeaderCertification
import seg3102.carhms.domain.member.valueobjects.SkillLevel
import seg3102.carhms.domain.trail.valueobjects.DifficultyLevel
import java.time.LocalDate
import java.time.LocalDateTime

class CloseHikeSteps(private val world: ContractWorld) {

    @Étantdonné("une randonnée avec la date limite d'inscription {string}")
    fun hikeWithDeadline(deadlineStr: String) {
        val deadline = LocalDateTime.parse(deadlineStr)
        world.clock.setDateTime(deadline.minusDays(2))
        val leader = world.createSeedMember(
            "Organisateur Clôture",
            skillLevel = SkillLevel.ADVANCED,
            certification = LeaderCertification("CERT-CL", LocalDate.of(2026, 1, 1), LocalDate.of(2027, 1, 1), SkillLevel.ADVANCED),
            roles = setOf(Role.HIKER, Role.HIKE_LEADER)
        )
        val trail = world.createSeedTrail("Sentier Clôture", DifficultyLevel.INTERMEDIATE)
        world.createSeedHike(
            title = "Rando Clôture",
            trail = trail,
            leader = leader,
            startDateTime = deadline.plusDays(2),
            registrationDeadline = deadline,
            capacity = 10,
            confirmedCount = 2
        )
    }

    @Étantdonné("une randonnée complète avec {int} inscrits confirmés et {int} en liste d'attente et une date limite {string}")
    fun fullHikeWithWaitlistAndDeadline(confirmed: Int, waitlisted: Int, deadlineStr: String) {
        val deadline = LocalDateTime.parse(deadlineStr)
        world.clock.setDateTime(deadline.minusDays(2))
        val leader = world.createSeedMember(
            "Organisateur Attente",
            skillLevel = SkillLevel.ADVANCED,
            certification = LeaderCertification("CERT-ATT", LocalDate.of(2026, 1, 1), LocalDate.of(2027, 1, 1), SkillLevel.ADVANCED),
            roles = setOf(Role.HIKER, Role.HIKE_LEADER)
        )
        val trail = world.createSeedTrail("Sentier Attente", DifficultyLevel.INTERMEDIATE)
        world.createSeedHike(
            title = "Rando Attente",
            trail = trail,
            leader = leader,
            startDateTime = deadline.plusDays(2),
            registrationDeadline = deadline,
            capacity = confirmed,
            confirmedCount = confirmed,
            waitlistCount = waitlisted
        )
    }

    @Quand("l'heure système atteint {string}")
    fun systemClockReaches(timeStr: String) {
        world.clock.setDateTime(LocalDateTime.parse(timeStr))
        world.closeHikeUseCase.closeHike(
            CloseHikeDto(
                hikeId = world.currentHikeId!!,
                closedBy = "SYSTEM_SCHEDULER"
            )
        )
    }

    @Alors("le statut de la randonnée bascule à {string}")
    fun hikeStatusBecomes(expectedStatus: String) {
        val hike = world.hikeRepository.findById(world.currentHikeId!!)!!
        assertEquals(HikeStatus.valueOf(expectedStatus), hike.status)
    }

    @Et("aucune nouvelle inscription n'est autorisée")
    fun noNewSignUpAllowed() {
        val newMember = world.createSeedMember("Nouveau Membre", skillLevel = SkillLevel.ADVANCED)
        var refused: DomainException? = null
        try {
            world.signUpForHikeUseCase.signUpForHike(
                SignUpForHikeDto(hikerId = newMember.id, hikeId = world.currentHikeId!!)
            )
        } catch (ex: DomainException) {
            refused = ex
        }
        assertNotNull(refused, "Une inscription après fermeture doit être refusée.")
    }

    @Et("aucune annulation d'inscription n'est plus acceptée")
    fun noIndividualCancellationAllowed() {
        val hike = world.hikeRepository.findById(world.currentHikeId!!)!!
        val confirmedMemberId = hike.confirmedRegistrations().first().memberId
        var refused: DomainException? = null
        try {
            world.cancelSignUpUseCase.cancelSignUp(
                CancelSignUpDto(hikerId = confirmedMemberId, hikeId = hike.id)
            )
        } catch (ex: DomainException) {
            refused = ex
        }
        assertNotNull(refused, "Une annulation individuelle après fermeture doit être refusée.")
    }

    @Et("les {int} inscriptions en liste d'attente passent au statut {string}")
    fun waitlistedRegistrationsExpire(expectedCount: Int, expectedStatus: String) {
        val hike = world.hikeRepository.findById(world.currentHikeId!!)!!
        val count = hike.registrations.count { it.status == RegistrationStatus.valueOf(expectedStatus) }
        assertEquals(expectedCount, count)
    }

    @Et("un courriel d'expiration de liste d'attente est envoyé aux {int} membres en attente")
    fun waitlistExpiredEmailsSent(expectedCount: Int) {
        val matching = world.emailService.sentEmails.filter {
            it.body.contains("WAITLIST_EXPIRED", ignoreCase = true) ||
                it.subject.contains("Clôture", ignoreCase = true)
        }
        assertEquals(expectedCount, matching.size)
        assertTrue(matching.all { it.recipientEmail.contains("@") })
    }
}
