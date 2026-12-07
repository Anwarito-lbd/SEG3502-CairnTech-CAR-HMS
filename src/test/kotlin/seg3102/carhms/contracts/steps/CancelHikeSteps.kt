package seg3102.carhms.contracts.steps

import io.cucumber.java.fr.Alors
import io.cucumber.java.fr.Et
import io.cucumber.java.fr.Quand
import io.cucumber.java.fr.Étantdonné
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import seg3102.carhms.application.dtos.queries.CancelHikeDto
import seg3102.carhms.domain.hike.valueobjects.HikeStatus
import seg3102.carhms.domain.hike.valueobjects.RegistrationStatus
import seg3102.carhms.domain.identity.valueobjects.Role
import seg3102.carhms.domain.member.entities.LeaderCertification
import seg3102.carhms.domain.member.valueobjects.SkillLevel
import seg3102.carhms.domain.trail.valueobjects.DifficultyLevel
import java.time.LocalDate
import java.time.LocalDateTime

class CancelHikeSteps(private val world: ContractWorld) {

    private var scheduledHikeDate: LocalDate = LocalDate.of(2026, 11, 5)
    private var scheduledTitle: String = "Boucle du Roi"

    @Étantdonné("une randonnée {string} programmée le {string}")
    fun hikeScheduledOn(title: String, dateStr: String) {
        scheduledTitle = title
        scheduledHikeDate = LocalDate.parse(dateStr)
        world.clock.setDateTime(scheduledHikeDate.minusDays(5).atTime(10, 0))
    }

    @Et("cette randonnée compte {int} inscrits confirmés et {int} en liste d'attente")
    fun hikeHasConfirmedAndWaitlisted(confirmed: Int, waitlisted: Int) {
        val leader = world.createSeedMember(
            "Organisateur Annulation",
            skillLevel = SkillLevel.ADVANCED,
            certification = LeaderCertification("CERT-CH", LocalDate.of(2026, 1, 1), LocalDate.of(2027, 1, 1), SkillLevel.ADVANCED),
            roles = setOf(Role.HIKER, Role.HIKE_LEADER)
        )
        world.currentMemberId = leader.id
        val trail = world.createSeedTrail("Sentier $scheduledTitle", DifficultyLevel.INTERMEDIATE)
        val hike = world.createSeedHike(
            title = scheduledTitle,
            trail = trail,
            leader = leader,
            startDateTime = scheduledHikeDate.atTime(9, 0),
            registrationDeadline = scheduledHikeDate.minusDays(2).atTime(18, 0),
            capacity = confirmed,
            confirmedCount = confirmed,
            waitlistCount = waitlisted
        )
        world.initialHikeStatus = hike.status
    }

    @Quand("l'organisateur annule la randonnée avec le motif {string}")
    fun organizerCancelsHike(reason: String) {
        val hike = world.hikeRepository.findById(world.currentHikeId!!)!!
        world.cancelHikeUseCase.cancelHike(
            CancelHikeDto(
                hikeId = hike.id,
                cancelledBy = hike.hikeLeaderId,
                reason = reason
            )
        )
    }

    @Quand("un administrateur annule la randonnée avec le motif {string}")
    fun adminCancelsHike(reason: String) {
        val admin = world.ensureDefaultAdmin()
        world.cancelHikeUseCase.cancelHike(
            CancelHikeDto(
                hikeId = world.currentHikeId!!,
                cancelledBy = admin.id,
                reason = reason
            )
        )
    }

    @Quand("un randonneur non organisateur tente d'annuler la randonnée avec le motif {string}")
    fun unauthorizedHikerTriesToCancelHike(reason: String) {
        val outsider = world.createSeedMember("Intrus Non Autorisé", roles = setOf(Role.HIKER))
        world.captureDomainError {
            world.cancelHikeUseCase.cancelHike(
                CancelHikeDto(
                    hikeId = world.currentHikeId!!,
                    cancelledBy = outsider.id,
                    reason = reason
                )
            )
        }
    }

    @Alors("le statut de la randonnée devient {string}")
    fun hikeStatusBecomesCancelled(expectedStatus: String) {
        val hike = world.hikeRepository.findById(world.currentHikeId!!)!!
        assertEquals(HikeStatus.valueOf(expectedStatus), hike.status)
    }

    @Et("toutes les {int} inscriptions \\(confirmées et liste d'attente\\) passent au statut {string}")
    fun allRegistrationsCancelled(expectedCount: Int, expectedStatus: String) {
        val hike = world.hikeRepository.findById(world.currentHikeId!!)!!
        val count = hike.registrations.count { it.status == RegistrationStatus.valueOf(expectedStatus) }
        assertEquals(expectedCount, count)
    }

    @Et("un courriel d'annulation est envoyé aux {int} randonneurs précisant le motif {string}")
    fun cancellationEmailsSentWithReason(expectedCount: Int, expectedReason: String) {
        val matching = world.emailService.sentEmails.filter {
            it.body.contains(expectedReason)
        }
        assertEquals(expectedCount, matching.size)
    }

    @Alors("la randonnée est annulée et tous les participants sont notifiés")
    fun hikeCancelledAndAllNotified() {
        val hike = world.hikeRepository.findById(world.currentHikeId!!)!!
        assertEquals(HikeStatus.CANCELLED, hike.status)
        assertTrue(hike.registrations.all { it.status == RegistrationStatus.CANCELLED })
        assertEquals(hike.registrations.size, world.emailService.sentEmails.size)
    }

    @Alors("le système refuse l'annulation de la randonnée")
    fun systemRefusesHikeCancellation() {
        assertNotNull(world.lastDomainError, "Une erreur d'autorisation était attendue.")
    }

    @Et("la randonnée conserve son statut initial")
    fun hikeKeepsInitialStatus() {
        val hike = world.hikeRepository.findById(world.currentHikeId!!)!!
        assertEquals(world.initialHikeStatus, hike.status)
    }
}
