package seg3102.carhms.contracts.steps

import io.cucumber.datatable.DataTable
import io.cucumber.java.fr.Alors
import io.cucumber.java.fr.Et
import io.cucumber.java.fr.Quand
import io.cucumber.java.fr.Étantdonné
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import seg3102.carhms.application.dtos.queries.RegisterCertificationDto
import seg3102.carhms.application.dtos.queries.SignUpForHikeDto
import seg3102.carhms.application.dtos.queries.UpdateHikerProfileDto
import seg3102.carhms.application.dtos.queries.UpdateMembershipStatusDto
import seg3102.carhms.domain.common.DomainException
import seg3102.carhms.domain.hike.valueobjects.RegistrationStatus
import seg3102.carhms.domain.identity.valueobjects.Role
import seg3102.carhms.domain.member.entities.LeaderCertification
import seg3102.carhms.domain.member.valueobjects.MembershipStatus
import seg3102.carhms.domain.member.valueobjects.SkillLevel
import seg3102.carhms.domain.trail.valueobjects.DifficultyLevel
import java.time.LocalDate
import java.time.LocalDateTime

class UpdateHikerSteps(private val world: ContractWorld) {

    @Étantdonné("un randonneur connecté {string}")
    fun connectedMember(name: String) {
        world.clock.setDateTime(LocalDateTime.of(2026, 10, 15, 10, 0))
        val member = world.createSeedMember(name, skillLevel = SkillLevel.INTERMEDIATE)
        world.currentMemberId = member.id
    }

    @Étantdonné("un randonneur connecté {string} de niveau {string} inscrit à une randonnée {string}")
    fun connectedMemberRegisteredToHardHike(name: String, skill: String, hikeDifficulty: String) {
        val now = LocalDateTime.of(2026, 10, 15, 10, 0)
        world.clock.setDateTime(now)
        val member = world.createSeedMember(name, skillLevel = SkillLevel.valueOf(skill))
        world.currentMemberId = member.id

        val leader = world.createSeedMember(
            "Organisateur Niveau",
            skillLevel = SkillLevel.EXPERT,
            certification = LeaderCertification("CERT-LVL", LocalDate.of(2026, 1, 1), LocalDate.of(2027, 1, 1), SkillLevel.EXPERT),
            roles = setOf(Role.HIKER, Role.HIKE_LEADER)
        )
        val trail = world.createSeedTrail("Sentier Escarpé", DifficultyLevel.valueOf(hikeDifficulty))
        val hike = world.createSeedHike(
            title = "Rando Escarpée",
            trail = trail,
            leader = leader,
            startDateTime = now.plusDays(10),
            registrationDeadline = now.plusDays(5),
            capacity = 10
        )
        val reg = world.registrationFactory.create(
            memberId = member.id,
            registeredAt = now.minusDays(1),
            registrationOrder = 1L,
            initialStatus = RegistrationStatus.CONFIRMED
        )
        hike.signUp(reg, now)
        world.hikeRepository.save(hike)
        world.currentHikeId = hike.id
    }

    @Étantdonné("un administrateur connecté")
    fun connectedAdmin() {
        world.clock.setDateTime(LocalDateTime.of(2026, 10, 15, 10, 0))
        world.ensureDefaultAdmin()
    }

    @Et("un randonneur {string}")
    fun aMemberNamed(name: String) {
        val member = world.createSeedMember(name, skillLevel = SkillLevel.INTERMEDIATE)
        world.currentMemberId = member.id
    }

    @Et("un randonneur avec une adhésion {string}")
    fun aMemberWithMembershipStatus(status: String) {
        val member = world.createSeedMember("Randonneur Statut", status = MembershipStatus.valueOf(status))
        world.currentMemberId = member.id
    }

    @Quand("Michel met à jour son numéro de téléphone vers {string} et son contact d'urgence")
    fun michelUpdatesPhoneAndEmergency(newPhone: String) {
        val member = world.memberRepository.findById(world.currentMemberId!!)!!
        world.updateHikerUseCase.updateHikerProfile(
            UpdateHikerProfileDto(
                hikerId = member.id,
                firstName = member.firstName,
                lastName = member.lastName,
                phone = newPhone,
                homeAddress = member.address.formatted(),
                emergencyContactName = "Lucie Tremblay",
                emergencyContactPhone = "613-555-7777",
                skillLevel = member.skillLevel
            )
        )
    }

    @Quand("Michel abaisse son niveau d'habileté vers {string}")
    fun michelLowersSkillLevel(newLevel: String) {
        val member = world.memberRepository.findById(world.currentMemberId!!)!!
        world.updateHikerUseCase.updateHikerProfile(
            UpdateHikerProfileDto(
                hikerId = member.id,
                firstName = member.firstName,
                lastName = member.lastName,
                phone = member.phone,
                homeAddress = member.address.formatted(),
                emergencyContactName = member.emergencyContact.name,
                emergencyContactPhone = member.emergencyContact.phone,
                skillLevel = SkillLevel.valueOf(newLevel)
            )
        )
    }

    @Quand("l'administrateur enregistre la certification suivante pour Julie :")
    fun adminRegistersCertificationForJulie(table: DataTable) {
        val data = table.asMap(String::class.java, String::class.java)
        val julie = world.membersByName["Julie"]!!
        world.updateHikerUseCase.registerLeaderCertification(
            RegisterCertificationDto(
                hikerId = julie.id,
                certificateNumber = data["numeroCertificat"]!!,
                issueDate = LocalDate.parse(data["dateDelivrance"]!!),
                expirationDate = LocalDate.parse(data["dateExpiration"]!!),
                maxOrganizerLevel = SkillLevel.valueOf(data["niveauOrganisateur"]!!),
                approvedBy = world.currentAdminId!!
            )
        )
    }

    @Quand("l'administrateur modifie le statut d'adhésion vers {string}")
    fun adminUpdatesMembershipStatus(newStatus: String) {
        world.updateHikerUseCase.updateMembershipStatus(
            UpdateMembershipStatusDto(
                hikerId = world.currentMemberId!!,
                status = MembershipStatus.valueOf(newStatus),
                updatedBy = world.currentAdminId!!
            )
        )
    }

    @Alors("les nouvelles informations sont enregistrées dans son profil")
    fun newProfileInfoSaved() {
        val member = world.memberRepository.findById(world.currentMemberId!!)!!
        assertEquals("613-555-9988", member.phone)
        assertEquals("Lucie Tremblay", member.emergencyContact.name)
        assertEquals("613-555-7777", member.emergencyContact.phone)
    }

    @Alors("son inscription confirmée à la randonnée est conservée")
    fun existingConfirmedRegistrationPreserved() {
        val hike = world.hikeRepository.findById(world.currentHikeId!!)!!
        val reg = hike.activeRegistrationOf(world.currentMemberId!!)
        assertNotNull(reg, "L'inscription antérieure ne devait pas être annulée automatiquement.")
        assertEquals(RegistrationStatus.CONFIRMED, reg!!.status)
    }

    @Et("un avertissement de niveau d'habileté lui est envoyé par courriel")
    fun skillLevelWarningEmailSent() {
        val member = world.memberRepository.findById(world.currentMemberId!!)!!
        assertTrue(
            world.emailService.sentEmails.any {
                it.recipientEmail == member.email && it.subject.contains("niveau", ignoreCase = true)
            },
            "Un courriel d'avertissement de niveau devait être envoyé au membre."
        )
    }

    @Alors("Julie devient reconnue comme organisatrice de randonnée")
    fun julieRecognizedAsOrganizer() {
        val julie = world.membersByName["Julie"]!!
        assertNotNull(julie.leaderCertification)
        val account = world.accountRepository.findByMemberId(julie.id)!!
        assertTrue(account.hasRole(Role.HIKE_LEADER))
    }

    @Et("Julie est habilitée à organiser des randonnées de difficulté jusqu'à {string}")
    fun julieAuthorizedUpToLevel(expectedLevel: String) {
        val julie = world.membersByName["Julie"]!!
        assertEquals(SkillLevel.valueOf(expectedLevel), julie.leaderCertification!!.maximumLevel)
    }

    @Alors("le statut du randonneur devient {string}")
    fun memberStatusBecomes(expectedStatus: String) {
        val member = world.memberRepository.findById(world.currentMemberId!!)!!
        assertEquals(MembershipStatus.valueOf(expectedStatus), member.status)
    }

    @Et("ce randonneur ne peut plus s'inscrire à de nouvelles randonnées")
    fun suspendedMemberCannotSignUp() {
        val leader = world.createSeedMember(
            "Organisateur Test Suspension",
            skillLevel = SkillLevel.ADVANCED,
            certification = LeaderCertification("CERT-SP", LocalDate.of(2026, 1, 1), LocalDate.of(2027, 1, 1), SkillLevel.ADVANCED),
            roles = setOf(Role.HIKER, Role.HIKE_LEADER)
        )
        val trail = world.createSeedTrail("Sentier Test Suspension", DifficultyLevel.BEGINNER)
        val now = LocalDateTime.now(world.clock)
        val hike = world.createSeedHike(
            title = "Rando Test Suspension",
            trail = trail,
            leader = leader,
            startDateTime = now.plusDays(10),
            registrationDeadline = now.plusDays(5),
            capacity = 10
        )
        var refused: DomainException? = null
        try {
            world.signUpForHikeUseCase.signUpForHike(
                SignUpForHikeDto(hikerId = world.currentMemberId!!, hikeId = hike.id)
            )
        } catch (ex: DomainException) {
            refused = ex
        }
        assertNotNull(refused, "Un membre suspendu ne doit pas pouvoir s'inscrire.")
    }
}
