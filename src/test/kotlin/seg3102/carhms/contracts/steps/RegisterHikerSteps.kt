package seg3102.carhms.contracts.steps

import io.cucumber.datatable.DataTable
import io.cucumber.java.fr.Alors
import io.cucumber.java.fr.Et
import io.cucumber.java.fr.Quand
import io.cucumber.java.fr.Étantdonné
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import seg3102.carhms.application.dtos.queries.RegisterHikerDto
import seg3102.carhms.domain.identity.valueobjects.Role
import seg3102.carhms.domain.member.valueobjects.MembershipStatus
import seg3102.carhms.domain.member.valueobjects.SkillLevel
import java.time.LocalDate
import java.time.LocalDateTime

class RegisterHikerSteps(private val world: ContractWorld) {

    @Étantdonné("un code d'invitation valide {string} a été émis pour le courriel {string}")
    fun invitationCodeIssued(code: String, email: String) {
        world.clock.setDateTime(LocalDateTime.of(2026, 10, 15, 10, 0))
        val invitation = world.invitationCodeFactory.create(
            code = code,
            email = email,
            issuedAt = LocalDateTime.now(world.clock).minusDays(1)
        )
        world.invitationRepository.save(invitation)
    }

    @Quand("un membre soumet le formulaire d'enregistrement avec :")
    fun memberSubmitsRegistrationForm(table: DataTable) {
        val data = table.asMap(String::class.java, String::class.java)
        val command = RegisterHikerDto(
            invitationCode = data["codeInvitation"]!!,
            email = data["courriel"]!!,
            firstName = data["prenom"]!!,
            lastName = data["nom"]!!,
            phone = data["telephone"]!!,
            homeAddress = data["adresse"]!!,
            dateOfBirth = LocalDate.parse(data["dateNaissance"]!!),
            emergencyContactName = data["contactUrgenceNom"]!!,
            emergencyContactPhone = data["contactUrgenceTel"]!!,
            skillLevel = SkillLevel.valueOf(data["niveauHabileté"]!!),
            liabilityWaiverAccepted = data["dechargeAcceptee"]!!.toBoolean(),
            legalGuardianName = data["tuteurLegal"]
        )
        world.lastRegisteredMemberId = world.registerHikerUseCase.registerHiker(command)
    }

    @Quand("un membre âgé de {int} ans soumet son inscription avec la décharge signée par son tuteur légal {string}")
    fun minorSubmitsWithGuardian(age: Int, guardianName: String) {
        val today = LocalDate.now(world.clock)
        val command = RegisterHikerDto(
            invitationCode = "INV-2026-99",
            email = "sophie.b@example.ca",
            firstName = "Sophie",
            lastName = "Bernard",
            phone = "613-555-0144",
            homeAddress = "123 Rue Principale, Ottawa",
            dateOfBirth = today.minusYears(age.toLong()),
            emergencyContactName = guardianName,
            emergencyContactPhone = "613-555-0199",
            skillLevel = SkillLevel.BEGINNER,
            liabilityWaiverAccepted = true,
            legalGuardianName = guardianName
        )
        world.lastRegisteredMemberId = world.registerHikerUseCase.registerHiker(command)
    }

    @Quand("un membre âgé de {int} ans soumet son inscription sans nom de tuteur légal")
    fun minorSubmitsWithoutGuardian(age: Int) {
        val today = LocalDate.now(world.clock)
        val command = RegisterHikerDto(
            invitationCode = "INV-2026-99",
            email = "sophie.b@example.ca",
            firstName = "Sophie",
            lastName = "Bernard",
            phone = "613-555-0144",
            homeAddress = "123 Rue Principale, Ottawa",
            dateOfBirth = today.minusYears(age.toLong()),
            emergencyContactName = "Paul Bernard",
            emergencyContactPhone = "613-555-0199",
            skillLevel = SkillLevel.BEGINNER,
            liabilityWaiverAccepted = true,
            legalGuardianName = null
        )
        world.captureDomainError {
            world.registerHikerUseCase.registerHiker(command)
        }
    }

    @Quand("un utilisateur tente de s'inscrire avec le code {string}")
    fun userTriesInvalidCode(code: String) {
        val command = RegisterHikerDto(
            invitationCode = code,
            email = "inconnu@example.ca",
            firstName = "Alex",
            lastName = "Dupont",
            phone = "613-555-0123",
            homeAddress = "45 Rue Bank",
            dateOfBirth = LocalDate.of(1995, 3, 10),
            emergencyContactName = "Marie Dupont",
            emergencyContactPhone = "613-555-0124",
            skillLevel = SkillLevel.BEGINNER,
            liabilityWaiverAccepted = true,
            legalGuardianName = null
        )
        world.captureDomainError {
            world.registerHikerUseCase.registerHiker(command)
        }
    }

    @Alors("le compte randonneur est créé avec un statut d'adhésion {string}")
    fun memberCreatedWithStatus(expectedStatus: String) {
        assertNotNull(world.lastRegisteredMemberId)
        val member = world.memberRepository.findById(world.lastRegisteredMemberId!!)!!
        assertEquals(MembershipStatus.valueOf(expectedStatus), member.status)
    }

    @Et("le code d'invitation {string} devient utilisé et non réutilisable")
    fun invitationCodeMarkedUsed(code: String) {
        val invitation = world.invitationRepository.findByCode(code)!!
        assertTrue(invitation.used, "Le code d'invitation doit être marqué comme utilisé.")
    }

    @Et("un compte utilisateur actif avec le rôle {string} est ouvert")
    fun userAccountOpenedWithRole(expectedRole: String) {
        val account = world.accountRepository.findByMemberId(world.lastRegisteredMemberId!!)
        assertNotNull(account, "Un compte utilisateur (Account) devait être ouvert pour le membre.")
        assertTrue(account!!.active)
        assertTrue(account.hasRole(Role.valueOf(expectedRole)))
    }

    @Alors("le compte randonneur est créé avec succès")
    fun minorMemberCreatedSuccessfully() {
        assertNotNull(world.lastRegisteredMemberId)
        val member = world.memberRepository.findById(world.lastRegisteredMemberId!!)
        assertNotNull(member)
        assertEquals(MembershipStatus.ACTIVE, member!!.status)
    }

    @Et("le nom du tuteur légal {string} est consigné dans le dossier")
    fun guardianRecordedInProfile(expectedGuardian: String) {
        val member = world.memberRepository.findById(world.lastRegisteredMemberId!!)!!
        assertEquals(expectedGuardian, member.legalGuardian?.name)
    }

    @Alors("le système rejette l'inscription avec un message d'erreur")
    fun registrationRejectedWithError() {
        assertNotNull(world.lastDomainError, "Une erreur métier était attendue.")
        assertTrue(world.lastDomainError!!.message!!.isNotBlank())
    }

    @Et("aucun compte randonneur n'est créé")
    fun noMemberCreated() {
        assertEquals(0, world.memberRepository.findAll().size)
        assertEquals(0, world.accountRepository.findAll().size)
    }
}
