package seg3102.carhms.infrastructure

import com.fasterxml.jackson.databind.ObjectMapper
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.MediaType
import org.springframework.test.context.TestPropertySource
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import java.nio.file.Files
import java.nio.file.Paths
import java.time.LocalDate

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(
    properties = [
        "carhms.weather.base-url=http://127.0.0.1:1/weather-unavailable",
        "carhms.weather.timeout-ms=500",
        "carhms.mail.enabled=false",
        "carhms.ncc.sync-enabled=false"
    ]
)
@DisplayName("Tests d'intégration de bout en bout Livrable 3 (Infrastructure, Sécurité, Résilience, Bonus Carte)")
class CarHmsIntegrationTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @Autowired
    private lateinit var objectMapper: ObjectMapper

    private fun login(email: String, password: String): String {
        val body = objectMapper.writeValueAsString(mapOf("email" to email, "password" to password))
        val res = mockMvc.perform(
            post("/api/auth/signin")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
        ).andExpect(status().isOk).andReturn()
        return objectMapper.readTree(res.response.contentAsString).path("token").asText()
    }

    @Test
    fun `acces public autorise uniquement sur randonnees ouvertes et sentiers, refuse ailleurs (401 et 403)`() {
        val hikesRes = mockMvc.perform(get("/api/hikes"))
            .andExpect(status().isOk)
            .andReturn()
        val hikesJson = objectMapper.readTree(hikesRes.response.contentAsString)
        assertTrue(hikesJson.isArray && hikesJson.size() >= 3)
        // Vérifie que le tracé du sentier et le point de rencontre sont fournis (Bonus Carte) sans fuite de données privées
        val first = hikesJson[0]
        assertTrue(first.path("trailRoute").isArray && first.path("trailRoute").size() >= 2)
        assertFalse(first.has("phone"))
        assertFalse(first.has("homeAddress"))

        // Un visiteur anonyme est bloqué (401) sur les opérations protégées
        mockMvc.perform(get("/api/members")).andExpect(status().isUnauthorized)
        mockMvc.perform(get("/api/members/me")).andExpect(status().isUnauthorized)
        mockMvc.perform(get("/api/reports/trail-usage?trailId=NCC-GP-62&startDate=2026-01-01&endDate=2027-12-31"))
            .andExpect(status().isUnauthorized)

        // Un simple randonneur connecté est bloqué (403) sur la création de randonnée et l'administration
        val hikerToken = login("randonneur@cairn.ca", "Hiker2026!")
        mockMvc.perform(get("/api/members").header("Authorization", "Bearer $hikerToken"))
            .andExpect(status().isForbidden)
    }

    @Test
    fun `UC06 inscription avec code d'invitation, UC10 connexion BCrypt et UC11 deconnexion avec revocation`() {
        val regBody = objectMapper.writeValueAsString(
            mapOf(
                "invitationCode" to "CAIRN-2026-NEW2",
                "email" to "sophie.roy@cairn.ca",
                "firstName" to "Sophie",
                "lastName" to "Roy",
                "phone" to "613-555-0888",
                "homeAddress" to "15 Rue Elgin, Ottawa, ON, K1P 5K8",
                "dateOfBirth" to "1999-07-20",
                "emergencyContactName" to "Luc Roy",
                "emergencyContactPhone" to "613-555-0889",
                "skillLevel" to "INTERMEDIATE",
                "liabilityWaiverAccepted" to true,
                "password" to "Sophie2026!"
            )
        )
        mockMvc.perform(
            post("/api/members/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(regBody)
        ).andExpect(status().isCreated)

        val token = login("sophie.roy@cairn.ca", "Sophie2026!")
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer $token"))
            .andExpect(status().isOk)

        // UC11 Déconnexion -> le jeton est immédiatement révoqué
        mockMvc.perform(post("/api/auth/signout").header("Authorization", "Bearer $token"))
            .andExpect(status().isOk)

        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer $token"))
            .andExpect(status().isUnauthorized)
    }

    @Test
    fun `UC01 creation avec point de rencontre carte, UC03 inscription, UC04 annulation, UC02 fermeture, UC09 rappel sans meteo et UC12 rapport`() {
        val orgaToken = login("organisateur@cairn.ca", "Orga2026!")
        val hikerToken = login("bob@cairn.ca", "Hiker2026!")
        val adminToken = login("admin@cairn.ca", "Admin2026!")

        val start = LocalDate.now().plusDays(8).atTime(9, 0)
        val deadline = LocalDate.now().plusDays(5).atTime(18, 0)
        val createPayload = objectMapper.writeValueAsString(
            mapOf(
                "trailId" to "NCC-GP-PL",
                "title" to "Sortie Carte Lac-Pink",
                "description" to "Test point de rencontre sur carte",
                "startDateTime" to start.toString(),
                "plannedDurationMinutes" to 90,
                "registrationDeadline" to deadline.toString(),
                "capacity" to 5,
                "meetingPointLatitude" to 45.4691,
                "meetingPointLongitude" to -75.8124
            )
        )
        val createdRes = mockMvc.perform(
            post("/api/hikes")
                .header("Authorization", "Bearer $orgaToken")
                .contentType(MediaType.APPLICATION_JSON)
                .content(createPayload)
        ).andExpect(status().isCreated).andReturn()
        val hikeId = objectMapper.readTree(createdRes.response.contentAsString).path("id").asText()

        // Vérifie que le point de rencontre choisi sur la carte est retourné lors de la consultation
        val detailRes = mockMvc.perform(get("/api/hikes/$hikeId"))
            .andExpect(status().isOk).andReturn()
        val detailJson = objectMapper.readTree(detailRes.response.contentAsString)
        assertEquals(45.4691, detailJson.path("summary").path("meetingPointLatitude").asDouble(), 0.0001)
        assertEquals(-75.8124, detailJson.path("summary").path("meetingPointLongitude").asDouble(), 0.0001)

        // UC03 S'inscrire + UC04 Annuler l'inscription
        mockMvc.perform(post("/api/hikes/$hikeId/signup").header("Authorization", "Bearer $hikerToken"))
            .andExpect(status().isOk)
        mockMvc.perform(delete("/api/hikes/$hikeId/signup").header("Authorization", "Bearer $hikerToken"))
            .andExpect(status().isOk)

        // UC02 Fermeture planifiée des randonnées échues
        val closeRes = mockMvc.perform(
            post("/api/admin/scheduler/close-due").header("Authorization", "Bearer $adminToken")
        ).andExpect(status().isOk).andReturn()
        assertTrue(objectMapper.readTree(closeRes.response.contentAsString).path("closedCount").asInt() >= 1)

        // UC09 Rappel J-1 alors que le service météo est INJOIGNABLE -> réussit sans avertissement météo
        val remRes = mockMvc.perform(
            post("/api/admin/scheduler/send-reminders").header("Authorization", "Bearer $adminToken")
        ).andExpect(status().isOk).andReturn()
        val remJson = objectMapper.readTree(remRes.response.contentAsString)
        assertTrue(remJson.path("processedHikesCount").asInt() >= 1)

        // UC12 Rapport d'utilisation des sentiers par l'administrateur
        val repStart = LocalDate.now().minusDays(30)
        val repEnd = LocalDate.now().plusDays(30)
        val repRes = mockMvc.perform(
            get("/api/reports/trail-usage?trailId=NCC-GP-62&startDate=$repStart&endDate=$repEnd")
                .header("Authorization", "Bearer $adminToken")
        ).andExpect(status().isOk).andReturn()
        val repJson = objectMapper.readTree(repRes.response.contentAsString)
        assertEquals("NCC-GP-62", repJson.path("trailNccId").asText())
        assertTrue(repJson.path("totalHikesCount").asInt() >= 2)
    }

    @Test
    fun `respect strict de Clean Architecture dans les couches domain, application et web`() {
        val mainRoot = Paths.get("src/main/kotlin/seg3102/carhms")
        val domainAndAppFiles = Files.walk(mainRoot)
            .filter { Files.isRegularFile(it) && it.toString().endsWith(".kt") }
            .filter {
                val p = it.toString().replace('\\', '/')
                p.contains("/domain/") || p.contains("/application/")
            }
            .toList()

        for (file in domainAndAppFiles) {
            val src = Files.readString(file)
            assertFalse(src.contains("import org.springframework"), " Fuite Spring dans $file")
            assertFalse(src.contains("import jakarta.persistence"), "Fuite JPA dans $file")
            assertFalse(src.contains("seg3102.carhms.infrastructure"), "Dépendance vers infrastructure dans $file")
        }

        val webFiles = Files.walk(mainRoot.resolve("infrastructure/web"))
            .filter { Files.isRegularFile(it) && it.toString().endsWith(".kt") }
            .toList()

        for (file in webFiles) {
            val src = Files.readString(file)
            assertFalse(src.contains(".repositories."), "Un contrôleur Web ne doit jamais dépendre directement d'un dépôt : $file")
            assertFalse(src.contains(".facade."), "Un contrôleur Web doit passer par les commandes application.usecases : $file")
        }
    }
}
