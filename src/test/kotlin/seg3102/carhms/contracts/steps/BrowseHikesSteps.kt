package seg3102.carhms.contracts.steps

import io.cucumber.datatable.DataTable
import io.cucumber.java.fr.Alors
import io.cucumber.java.fr.Et
import io.cucumber.java.fr.Mais
import io.cucumber.java.fr.Quand
import io.cucumber.java.fr.Étantdonné
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import seg3102.carhms.application.dtos.queries.BrowseHikesQueryDto
import seg3102.carhms.domain.hike.valueobjects.HikeStatus
import seg3102.carhms.domain.identity.valueobjects.Role
import seg3102.carhms.domain.member.entities.LeaderCertification
import seg3102.carhms.domain.member.valueobjects.SkillLevel
import seg3102.carhms.domain.trail.valueobjects.DifficultyLevel
import java.time.LocalDate
import java.time.LocalDateTime

class BrowseHikesSteps(private val world: ContractWorld) {

    @Étantdonné("la date actuelle est {string}")
    fun currentDateIs(dateStr: String) {
        world.clock.setDateTime(LocalDate.parse(dateStr).atTime(10, 0))
    }

    @Et("les randonnées suivantes sont enregistrées dans le système :")
    fun seedHikesTable(table: DataTable) {
        val leader = world.createSeedMember(
            "Jean-Luc Guide",
            skillLevel = SkillLevel.EXPERT,
            certification = LeaderCertification("CERT-BR", LocalDate.of(2026, 1, 1), LocalDate.of(2027, 1, 1), SkillLevel.EXPERT),
            roles = setOf(Role.HIKER, Role.HIKE_LEADER)
        )
        for (row in table.asMaps(String::class.java, String::class.java)) {
            val title = row["titre"]!!.trim()
            val trailName = row["sentier"]!!.trim()
            val date = LocalDate.parse(row["date"]!!.trim())
            val difficulty = DifficultyLevel.valueOf(row["difficulte"]!!.trim())
            val status = HikeStatus.valueOf(row["statut"]!!.trim())
            val remainingPlaces = row["places"]!!.trim().toInt()
            val capacity = if (remainingPlaces > 0) remainingPlaces + 2 else 10
            val confirmed = capacity - remainingPlaces

            val trail = world.trailsByName[trailName] ?: world.createSeedTrail(trailName, difficulty)
            world.createSeedHike(
                title = title,
                trail = trail,
                leader = leader,
                startDateTime = date.atTime(9, 0),
                registrationDeadline = date.minusDays(2).atTime(18, 0),
                capacity = capacity,
                confirmedCount = confirmed,
                forceStatus = status
            )
        }
    }

    @Étantdonné("un randonneur connecté a un niveau d'habileté {string}")
    fun connectedHikerWithSkill(level: String) {
        val member = world.createSeedMember("Randonneur Connecté", skillLevel = SkillLevel.valueOf(level))
        world.currentMemberId = member.id
    }

    @Quand("un visiteur consulte la liste des randonnées ouvertes")
    fun visitorBrowsesOpenHikes() {
        world.lastBrowseResults = world.browseHikesUseCase.browseHikes(BrowseHikesQueryDto())
    }

    @Quand("un utilisateur recherche des randonnées sur le sentier {string}")
    fun userSearchesByTrailName(trailName: String) {
        world.lastBrowseResults = world.browseHikesUseCase.browseHikes(
            BrowseHikesQueryDto(trailName = trailName)
        )
    }

    @Quand("il consulte les randonnées adaptées à son profil")
    fun connectedHikerBrowsesCompatible() {
        world.lastBrowseResults = world.browseHikesUseCase.browseHikes(
            BrowseHikesQueryDto(connectedHikerId = world.currentMemberId)
        )
    }

    @Alors("le système affiche {int} randonnées triées par date chronologique")
    fun displaysHikesSortedChronologically(expectedCount: Int) {
        assertEquals(expectedCount, world.lastBrowseResults.size)
        val dates = world.lastBrowseResults.map { it.startDateTime }
        assertEquals(dates.sorted(), dates, "Les randonnées doivent être triées chronologiquement.")
    }

    @Et("chaque entrée indique le sentier, l'organisateur, la difficulté et les places restantes")
    fun eachEntryHasRequiredFields() {
        assertTrue(world.lastBrowseResults.isNotEmpty())
        for (summary in world.lastBrowseResults) {
            assertTrue(summary.trailName.isNotBlank())
            assertTrue(summary.organizerName.isNotBlank())
            assertTrue(summary.remainingSeats >= 0)
        }
    }

    @Alors("le système retourne uniquement la randonnée {string}")
    fun returnsOnlyHike(expectedTitle: String) {
        assertEquals(1, world.lastBrowseResults.size)
        assertEquals(expectedTitle, world.lastBrowseResults.first().title)
    }

    @Alors("le système affiche les randonnées de difficulté {string} et {string}")
    fun displaysDifficulties(d1: String, d2: String) {
        val actualDifficulties = world.lastBrowseResults.map { it.difficulty }.toSet()
        assertTrue(actualDifficulties.contains(DifficultyLevel.valueOf(d1)))
        assertTrue(actualDifficulties.contains(DifficultyLevel.valueOf(d2)))
    }

    @Mais("le système n'inclut pas la randonnée {string} de niveau {string}")
    fun excludesHike(excludedTitle: String, @Suppress("UNUSED_PARAMETER") level: String) {
        assertFalse(
            world.lastBrowseResults.any { it.title == excludedTitle },
            "La randonnée '$excludedTitle' ne devait pas être incluse."
        )
    }
}
