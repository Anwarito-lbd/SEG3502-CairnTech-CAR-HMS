package seg3102.carhms.contracts.steps

import io.cucumber.datatable.DataTable
import io.cucumber.java.fr.Alors
import io.cucumber.java.fr.Et
import io.cucumber.java.fr.Quand
import io.cucumber.java.fr.Étantdonné
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import seg3102.carhms.application.dtos.queries.CreateHikeDto
import seg3102.carhms.domain.hike.valueobjects.HikeStatus
import seg3102.carhms.domain.identity.valueobjects.Role
import seg3102.carhms.domain.member.entities.LeaderCertification
import seg3102.carhms.domain.member.valueobjects.MembershipStatus
import seg3102.carhms.domain.member.valueobjects.SkillLevel
import seg3102.carhms.domain.trail.valueobjects.DifficultyLevel
import seg3102.carhms.domain.trail.valueobjects.OpeningSeason
import java.time.LocalDate
import java.time.LocalDateTime

class CreateHikeSteps(private val world: ContractWorld) {

    @Étantdonné("un organisateur {string} avec une certification valide jusqu'au {string} de niveau {string}")
    fun organizerWithCertification(name: String, expirationDate: String, level: String) {
        world.clock.setDateTime(LocalDateTime.of(2026, 10, 15, 10, 0))
        val cert = LeaderCertification(
            certificationNumber = "CERT-${name.uppercase()}-2026",
            issuedAt = LocalDate.of(2026, 1, 1),
            expiresAt = LocalDate.parse(expirationDate),
            maximumLevel = SkillLevel.valueOf(level)
        )
        val organizer = world.createSeedMember(
            displayName = name,
            status = MembershipStatus.ACTIVE,
            skillLevel = SkillLevel.valueOf(level),
            certification = cert,
            roles = setOf(Role.HIKER, Role.HIKE_LEADER)
        )
        world.currentMemberId = organizer.id
    }

    @Et("un sentier réel de la CCN {string} de difficulté {string} ouvert toute l'année")
    fun nccTrailAllYear(trailName: String, difficulty: String) {
        world.createSeedTrail(
            name = trailName,
            difficulty = DifficultyLevel.valueOf(difficulty),
            openingSeasons = listOf(OpeningSeason.ALL_YEAR),
            hikingAllowed = true
        )
    }

    @Étantdonné("la certification d'Éric expire le {string}")
    fun ericCertificationExpiresOn(expirationDate: String) {
        val eric = world.membersByName["Éric"]!!
        eric.assignCertification(
            LeaderCertification(
                certificationNumber = "CERT-ERIC-SHORT",
                issuedAt = LocalDate.of(2026, 1, 1),
                expiresAt = LocalDate.parse(expirationDate),
                maximumLevel = SkillLevel.ADVANCED
            )
        )
        world.memberRepository.save(eric)
    }

    @Étantdonné("un sentier très difficile {string} de niveau {string}")
    fun difficultTrail(trailName: String, level: String) {
        world.createSeedTrail(
            name = trailName,
            difficulty = DifficultyLevel.valueOf(level),
            openingSeasons = listOf(OpeningSeason.ALL_YEAR),
            hikingAllowed = true
        )
    }

    @Quand("Éric soumet la création de randonnée avec :")
    fun ericSubmitsHikeCreation(table: DataTable) {
        val data = table.asMap(String::class.java, String::class.java)
        val eric = world.membersByName["Éric"]!!
        val trailName = data["sentier"]!!
        val trail = world.trailsByName[trailName]!!
        val command = CreateHikeDto(
            organizerId = eric.id,
            trailId = trail.nccId,
            title = data["titre"]!!,
            description = "Sortie automnale sur $trailName",
            startDateTime = LocalDateTime.parse(data["dateHeureDebut"]!!),
            plannedDurationMinutes = data["dureePrevueMinutes"]!!.toInt(),
            registrationDeadline = LocalDateTime.parse(data["dateLimiteInscription"]!!),
            capacity = data["capacite"]!!.toInt(),
            meetingPointLatitude = data["pointRencontreLatitude"]?.toDouble(),
            meetingPointLongitude = data["pointRencontreLongitude"]?.toDouble()
        )
        val id = world.createHikeUseCase.createHike(command)
        world.lastCreatedHikeId = id
        world.currentHikeId = id
    }

    @Quand("Éric tente de fixer la date limite à {string} pour une randonnée le {string} \\(20 jours d'écart\\)")
    fun ericTriesDeadlineTooEarly(deadlineDate: String, hikeDate: String) {
        val eric = world.membersByName["Éric"]!!
        val trail = world.trailsByName["Sentier des Loups"]!!
        val command = CreateHikeDto(
            organizerId = eric.id,
            trailId = trail.nccId,
            title = "Rando délai trop long",
            description = "Test délai > 14 jours",
            startDateTime = LocalDate.parse(hikeDate).atTime(9, 0),
            plannedDurationMinutes = 120,
            registrationDeadline = LocalDate.parse(deadlineDate).atTime(18, 0),
            capacity = 10
        )
        world.captureDomainError {
            world.createHikeUseCase.createHike(command)
        }
    }

    @Quand("Éric tente de créer une randonnée pour le {string}")
    fun ericTriesCreateHikeOnDate(hikeDate: String) {
        val eric = world.membersByName["Éric"]!!
        val trail = world.trailsByName["Sentier des Loups"]!!
        val start = LocalDate.parse(hikeDate).atTime(9, 0)
        val command = CreateHikeDto(
            organizerId = eric.id,
            trailId = trail.nccId,
            title = "Rando certification expirée",
            description = "Test certification expirée",
            startDateTime = start,
            plannedDurationMinutes = 120,
            registrationDeadline = start.minusDays(5),
            capacity = 10
        )
        world.captureDomainError {
            world.createHikeUseCase.createHike(command)
        }
    }

    @Quand("Éric \\(niveau organisateur ADVANCED\\) tente de créer une randonnée sur {string}")
    fun ericTriesCreateHikeOnDifficultTrail(trailName: String) {
        val eric = world.membersByName["Éric"]!!
        val trail = world.trailsByName[trailName]!!
        val command = CreateHikeDto(
            organizerId = eric.id,
            trailId = trail.nccId,
            title = "Ascension $trailName",
            description = "Test niveau insuffisant",
            startDateTime = LocalDateTime.of(2026, 10, 30, 9, 0),
            plannedDurationMinutes = 180,
            registrationDeadline = LocalDateTime.of(2026, 10, 25, 18, 0),
            capacity = 8
        )
        world.captureDomainError {
            world.createHikeUseCase.createHike(command)
        }
    }

    @Alors("la randonnée est enregistrée avec succès avec le statut {string}")
    fun hikeSavedWithStatus(expectedStatus: String) {
        val id = world.lastCreatedHikeId
        assertNotNull(id, "L'identifiant de la randonnée créée ne doit pas être nul.")
        val hike = world.hikeRepository.findById(id!!)
        assertNotNull(hike, "La randonnée doit être persistée dans le dépôt.")
        assertEquals(HikeStatus.valueOf(expectedStatus), hike!!.status)
    }

    @Et("le point de rassemblement enregistré est le départ du sentier {string}")
    fun meetingPointIsTrailStart(trailName: String) {
        val hike = world.hikeRepository.findById(world.lastCreatedHikeId!!)!!
        val trail = world.trailsByName[trailName]!!
        assertEquals(trail.coordinates.latitude, hike.meetingPoint.latitude)
        assertEquals(trail.coordinates.longitude, hike.meetingPoint.longitude)
    }

    @Et("le point de rassemblement enregistré est à la latitude {string} et à la longitude {string}")
    fun meetingPointIs(latitudeText: String, longitudeText: String) {
        val latitude = latitudeText.toDouble()
        val longitude = longitudeText.toDouble()
        val hike = world.hikeRepository.findById(world.lastCreatedHikeId!!)!!
        assertEquals(latitude, hike.meetingPoint.latitude)
        assertEquals(longitude, hike.meetingPoint.longitude)
    }

    @Alors("le système refuse la création car le point de rassemblement est hors des coordonnées valides")
    fun creationRefusedInvalidMeetingPoint() {
        assertNotNull(world.lastDomainError, "Une erreur de domaine était attendue.")
        assertTrue(world.lastDomainError!!.message!!.contains("point de rassemblement"))
        assertTrue(world.hikeRepository.findAll().isEmpty(), "Aucune randonnée ne doit être enregistrée.")
    }

    @Quand("Éric tente de créer une randonnée avec le point de rassemblement à la latitude {string} et à la longitude {string}")
    fun ericTriesInvalidMeetingPoint(latitudeText: String, longitudeText: String) {
        val latitude = latitudeText.toDouble()
        val longitude = longitudeText.toDouble()
        val eric = world.membersByName["Éric"]!!
        val trail = world.trailsByName["Sentier des Loups"]!!
        val start = LocalDateTime.of(2026, 10, 30, 9, 30)
        val command = CreateHikeDto(
            organizerId = eric.id,
            trailId = trail.nccId,
            title = "Point de rassemblement invalide",
            description = "Test du point de rassemblement",
            startDateTime = start,
            plannedDurationMinutes = 120,
            registrationDeadline = start.minusDays(5),
            capacity = 10,
            meetingPointLatitude = latitude,
            meetingPointLongitude = longitude
        )
        world.captureDomainError {
            world.createHikeUseCase.createHike(command)
        }
    }

    @Et("un identifiant unique lui est attribué")
    fun hikeHasUniqueId() {
        assertNotNull(world.lastCreatedHikeId)
    }

    @Et("les membres peuvent désormais s'y inscrire")
    fun membersCanSignUp() {
        val hike = world.hikeRepository.findById(world.lastCreatedHikeId!!)!!
        assertEquals(HikeStatus.OPEN, hike.status)
        assertTrue(hike.getAvailablePlaces() > 0)
    }

    @Alors("le système refuse la création car la date limite précède la randonnée de plus de 2 semaines")
    fun creationRefusedDeadlineTooEarly() {
        assertNotNull(world.lastDomainError, "Une erreur métier de date limite était attendue.")
        assertTrue(world.lastDomainError!!.message!!.contains("2 semaines", ignoreCase = true))
    }

    @Alors("le système rejette la création car sa certification sera expirée")
    fun creationRefusedCertificationExpired() {
        assertNotNull(world.lastDomainError, "Une erreur métier de certification expirée était attendue.")
        assertTrue(world.lastDomainError!!.message!!.contains("certification", ignoreCase = true))
    }

    @Alors("le système rejette la création car la difficulté du sentier dépasse son niveau certifié")
    fun creationRefusedLevelExceeded() {
        assertNotNull(world.lastDomainError, "Une erreur métier de niveau certifié était attendue.")
        assertTrue(world.lastDomainError!!.message!!.contains("niveau", ignoreCase = true))
    }
}
