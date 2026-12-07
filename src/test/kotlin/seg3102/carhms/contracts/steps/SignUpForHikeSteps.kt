package seg3102.carhms.contracts.steps

import io.cucumber.java.fr.Alors
import io.cucumber.java.fr.Et
import io.cucumber.java.fr.Quand
import io.cucumber.java.fr.Étantdonné
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import seg3102.carhms.application.dtos.queries.SignUpForHikeDto
import seg3102.carhms.domain.hike.valueobjects.HikeStatus
import seg3102.carhms.domain.hike.valueobjects.RegistrationStatus
import seg3102.carhms.domain.identity.valueobjects.Role
import seg3102.carhms.domain.member.entities.LeaderCertification
import seg3102.carhms.domain.member.valueobjects.MembershipStatus
import seg3102.carhms.domain.member.valueobjects.SkillLevel
import seg3102.carhms.domain.trail.valueobjects.DifficultyLevel
import java.time.LocalDate
import java.time.LocalDateTime

class SignUpForHikeSteps(private val world: ContractWorld) {

    @Étantdonné("un randonneur {string} avec une adhésion {string} et un niveau {string}")
    fun hikerWithMembershipAndSkill(name: String, membershipStatus: String, skillLevel: String) {
        world.clock.setDateTime(LocalDateTime.of(2026, 10, 15, 10, 0))
        val member = world.createSeedMember(
            displayName = name,
            status = MembershipStatus.valueOf(membershipStatus),
            skillLevel = SkillLevel.valueOf(skillLevel)
        )
        world.currentMemberId = member.id
    }

    @Et("une randonnée ouverte {string} de niveau {string} avec une capacité maximale de {int}")
    fun openHikeWithLevelAndCapacity(title: String, difficulty: String, capacity: Int) {
        val leader = world.createSeedMember(
            "Organisateur $title",
            skillLevel = SkillLevel.EXPERT,
            certification = LeaderCertification("CERT-SU", LocalDate.of(2026, 1, 1), LocalDate.of(2027, 1, 1), SkillLevel.EXPERT),
            roles = setOf(Role.HIKER, Role.HIKE_LEADER)
        )
        val trail = world.createSeedTrail("Sentier $title", DifficultyLevel.valueOf(difficulty))
        world.createSeedHike(
            title = title,
            trail = trail,
            leader = leader,
            startDateTime = LocalDateTime.of(2026, 10, 30, 9, 0),
            registrationDeadline = LocalDateTime.of(2026, 10, 25, 18, 0),
            capacity = capacity
        )
    }

    @Étantdonné("la randonnée compte actuellement {int} inscriptions confirmées")
    fun hikeHasConfirmedRegistrations(count: Int) {
        val existing = world.hikeRepository.findById(world.currentHikeId!!)!!
        val trail = world.trailRepository.findById(existing.trailId)!!
        val leader = world.memberRepository.findById(existing.hikeLeaderId)!!
        world.createSeedHike(
            title = existing.title,
            trail = trail,
            leader = leader,
            startDateTime = existing.schedule.startDateTime,
            registrationDeadline = existing.schedule.registrationDeadline,
            capacity = existing.capacity.maximumParticipants,
            confirmedCount = count
        )
    }

    @Étantdonné("la randonnée a le statut {string} avec {int} participants")
    fun hikeHasStatusWithParticipants(status: String, count: Int) {
        val existing = world.hikeRepository.findById(world.currentHikeId!!)!!
        val trail = world.trailRepository.findById(existing.trailId)!!
        val leader = world.memberRepository.findById(existing.hikeLeaderId)!!
        world.createSeedHike(
            title = existing.title,
            trail = trail,
            leader = leader,
            startDateTime = existing.schedule.startDateTime,
            registrationDeadline = existing.schedule.registrationDeadline,
            capacity = existing.capacity.maximumParticipants,
            confirmedCount = count,
            forceStatus = HikeStatus.valueOf(status)
        )
    }

    @Étantdonné("un randonneur débutant {string} de niveau {string}")
    fun beginnerHiker(name: String, level: String) {
        val member = world.createSeedMember(
            displayName = name,
            status = MembershipStatus.ACTIVE,
            skillLevel = SkillLevel.valueOf(level)
        )
        world.currentMemberId = member.id
    }

    @Et("une randonnée difficile {string} de niveau {string}")
    fun hardHike(title: String, level: String) {
        openHikeWithLevelAndCapacity(title, level, 10)
    }

    @Quand("Luc confirme son inscription à {string}")
    fun lucSignsUp(hikeTitle: String) {
        val luc = world.membersByName["Luc"]!!
        val hike = world.hikesByTitle[hikeTitle]!!
        world.currentHikeId = hike.id
        world.lastSignUpResult = world.signUpForHikeUseCase.signUpForHike(
            SignUpForHikeDto(hikerId = luc.id, hikeId = hike.id)
        )
    }

    @Quand("Marc tente de s'inscrire à {string}")
    fun marcTriesToSignUp(hikeTitle: String) {
        val marc = world.membersByName["Marc"]!!
        val hike = world.hikesByTitle[hikeTitle]!!
        world.currentHikeId = hike.id
        world.captureDomainError {
            world.signUpForHikeUseCase.signUpForHike(
                SignUpForHikeDto(hikerId = marc.id, hikeId = hike.id)
            )
        }
    }

    @Alors("son inscription a le statut {string}")
    fun registrationHasStatus(expectedStatus: String) {
        assertNotNull(world.lastSignUpResult)
        assertEquals(RegistrationStatus.valueOf(expectedStatus), world.lastSignUpResult!!.status)
    }

    @Et("la randonnée compte désormais {int} participants")
    fun hikeNowHasParticipants(expectedCount: Int) {
        val hike = world.hikeRepository.findById(world.currentHikeId!!)!!
        assertEquals(expectedCount, hike.confirmedRegistrations().size)
    }

    @Et("un courriel de confirmation est envoyé à Luc")
    fun confirmationEmailSentToLuc() {
        val luc = world.membersByName["Luc"]!!
        assertTrue(
            world.emailService.sentEmails.any {
                it.recipientEmail == luc.email && it.subject.contains("Confirmation", ignoreCase = true)
            },
            "Un courriel de confirmation devait être envoyé à Luc."
        )
    }

    @Et("le statut de la randonnée bascule automatiquement à {string}")
    fun hikeStatusAutomaticallyBecomes(expectedStatus: String) {
        val hike = world.hikeRepository.findById(world.currentHikeId!!)!!
        assertEquals(HikeStatus.valueOf(expectedStatus), hike.status)
    }

    @Et("sa position dans la liste d'attente est {int}")
    fun waitlistPositionIs(expectedPos: Int) {
        assertEquals(expectedPos, world.lastSignUpResult!!.waitlistPosition)
    }

    @Et("Luc reçoit un courriel lui indiquant sa position d'attente")
    fun waitlistEmailSentToLuc() {
        val luc = world.membersByName["Luc"]!!
        assertTrue(
            world.emailService.sentEmails.any {
                it.recipientEmail == luc.email && it.body.contains("position 1", ignoreCase = true)
            },
            "Un courriel indiquant la position en liste d'attente devait être envoyé à Luc."
        )
    }

    @Alors("le système refuse l'inscription car la difficulté dépasse son niveau autorisé")
    fun signUpRefusedDueToDifficulty() {
        assertNotNull(world.lastDomainError, "Une erreur métier de niveau d'habileté était attendue.")
        assertTrue(world.lastDomainError!!.message!!.contains("niveau", ignoreCase = true))
    }
}
