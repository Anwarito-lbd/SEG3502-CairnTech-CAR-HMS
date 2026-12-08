package seg3102.carhms.infrastructure

import com.fasterxml.jackson.databind.ObjectMapper
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.MediaType
import org.springframework.test.context.TestPropertySource
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import seg3102.carhms.application.dtos.queries.SignInDto
import seg3102.carhms.application.dtos.queries.SignOutDto
import seg3102.carhms.application.usecases.implementation.SignInImpl
import seg3102.carhms.application.usecases.implementation.SignOutImpl
import seg3102.carhms.domain.common.DomainException
import seg3102.carhms.domain.common.EntityNotFoundException
import seg3102.carhms.domain.hike.entities.Hike
import seg3102.carhms.domain.hike.entities.Registration
import seg3102.carhms.domain.hike.facade.HikeFacadeImpl
import seg3102.carhms.domain.hike.services.HikeEligibilityService
import seg3102.carhms.domain.hike.valueobjects.CancellationReason
import seg3102.carhms.domain.hike.valueobjects.Capacity
import seg3102.carhms.domain.hike.valueobjects.HikeSchedule
import seg3102.carhms.domain.hike.valueobjects.HikeStatus
import seg3102.carhms.domain.hike.valueobjects.MeetingPoint
import seg3102.carhms.domain.hike.valueobjects.RegistrationStatus
import seg3102.carhms.domain.identity.entities.Account
import seg3102.carhms.domain.identity.facade.IdentityFacadeImpl
import seg3102.carhms.domain.identity.valueobjects.PasswordHash
import seg3102.carhms.domain.identity.valueobjects.Role
import seg3102.carhms.domain.member.entities.LeaderCertification
import seg3102.carhms.domain.member.entities.Member
import seg3102.carhms.domain.member.facade.MemberFacadeImpl
import seg3102.carhms.domain.member.services.MemberRegistrationPolicy
import seg3102.carhms.domain.member.valueobjects.Address
import seg3102.carhms.domain.member.valueobjects.EmergencyContact
import seg3102.carhms.domain.member.valueobjects.LiabilityWaiver
import seg3102.carhms.domain.member.valueobjects.MembershipStatus
import seg3102.carhms.domain.member.valueobjects.SkillLevel
import seg3102.carhms.domain.notification.facade.NotificationFacadeImpl
import seg3102.carhms.domain.notification.services.NotificationMessageComposer
import seg3102.carhms.domain.reporting.facade.ReportingFacadeImpl
import seg3102.carhms.domain.reporting.services.TrailUsageCalculator
import seg3102.carhms.domain.reporting.valueobjects.DateRange
import seg3102.carhms.domain.trail.entities.Trail
import seg3102.carhms.domain.trail.facade.TrailFacadeImpl
import seg3102.carhms.domain.trail.valueobjects.DifficultyLevel
import seg3102.carhms.domain.trail.valueobjects.GeoCoordinates
import seg3102.carhms.domain.trail.valueobjects.OpeningSeason
import seg3102.carhms.domain.trail.valueobjects.SurfaceType
import seg3102.carhms.infrastructure.security.BCryptPasswordHasher
import seg3102.carhms.infrastructure.security.JwtTokenService
import seg3102.carhms.stubs.InMemoryAccountRepository
import seg3102.carhms.stubs.InMemoryHikeRepository
import seg3102.carhms.stubs.InMemoryInvitationRepository
import seg3102.carhms.stubs.InMemoryMemberRepository
import seg3102.carhms.stubs.InMemoryNotificationRepository
import seg3102.carhms.stubs.InMemoryTrailRepository
import seg3102.carhms.stubs.MutableClock
import seg3102.carhms.stubs.StubAccountFactory
import seg3102.carhms.stubs.StubCertificationFactory
import seg3102.carhms.stubs.StubDomainEventPublisher
import seg3102.carhms.stubs.StubEmailService
import seg3102.carhms.stubs.StubHikeFactory
import seg3102.carhms.stubs.StubMemberFactory
import seg3102.carhms.stubs.StubNotificationFactory
import seg3102.carhms.stubs.StubRegistrationFactory
import seg3102.carhms.stubs.StubWeatherPort
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.MonthDay
import java.util.UUID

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
@DisplayName("Tests Livrable 3 : Reporting (UC12), Authentification (UC10/UC11) et Contrôle d'accès par rôles")
class SecurityAndReportingTest {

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

    @Nested
    @DisplayName("UC12 — Tests unitaires de ReportingFacadeImpl, TrailUsageCalculator et DateRange")
    inner class ReportingFacadeUnitTests {

        private val clock = MutableClock(LocalDateTime.of(2026, 11, 15, 10, 0))

        private fun createReportingFixture(): Triple<ReportingFacadeImpl, InMemoryHikeRepository, Triple<Trail, UUID, UUID>> {
            val trailRepo = InMemoryTrailRepository()
            val hikeRepo = InMemoryHikeRepository()
            val memberRepo = InMemoryMemberRepository()
            val accountRepo = InMemoryAccountRepository()
            val invitationRepo = InMemoryInvitationRepository()
            val notifRepo = InMemoryNotificationRepository()
            val events = StubDomainEventPublisher()

            val trailFacade = TrailFacadeImpl(trailRepo)
            val identityFacade = IdentityFacadeImpl(
                invitationRepository = invitationRepo,
                accountRepository = accountRepo,
                accountFactory = StubAccountFactory(),
                eventPublisher = events,
                clock = clock
            )
            val memberFacade = MemberFacadeImpl(
                memberRepository = memberRepo,
                memberFactory = StubMemberFactory(),
                certificationFactory = StubCertificationFactory(),
                identityFacade = identityFacade,
                registrationPolicy = MemberRegistrationPolicy(),
                eventPublisher = events,
                clock = clock
            )
            val notificationFacade = NotificationFacadeImpl(
                notificationFactory = StubNotificationFactory(),
                notificationRepository = notifRepo,
                messageComposer = NotificationMessageComposer(),
                emailService = StubEmailService(),
                weatherPort = StubWeatherPort(),
                eventPublisher = events,
                clock = clock
            )
            val hikeFacade = HikeFacadeImpl(
                hikeRepository = hikeRepo,
                hikeFactory = StubHikeFactory(),
                registrationFactory = StubRegistrationFactory(),
                eligibilityService = HikeEligibilityService(),
                memberFacade = memberFacade,
                trailFacade = trailFacade,
                identityFacade = identityFacade,
                notificationFacade = notificationFacade,
                eventPublisher = events,
                clock = clock
            )
            val reportingFacade = ReportingFacadeImpl(
                trailFacade = trailFacade,
                hikeFacade = hikeFacade,
                identityFacade = identityFacade,
                calculator = TrailUsageCalculator(),
                clock = clock
            )

            val trail = Trail(
                id = UUID.randomUUID(),
                nccId = "NCC-TEST-01",
                name = "Sentier Test Gatineau",
                difficulty = DifficultyLevel.INTERMEDIATE,
                surface = SurfaceType.NATURAL,
                hikingAllowed = true,
                openingSeasons = listOf(OpeningSeason(MonthDay.of(1, 1), MonthDay.of(12, 31))),
                coordinates = GeoCoordinates(45.50, -75.90)
            )
            trailRepo.save(trail)

            val adminId = UUID.randomUUID()
            accountRepo.save(
                Account(
                    id = UUID.randomUUID(),
                    memberId = adminId,
                    email = "admin.report@cairn.ca",
                    passwordHash = PasswordHash("hash-admin"),
                    active = true,
                    initialRoles = setOf(Role.ADMIN, Role.HIKER)
                )
            )

            val hikerId = UUID.randomUUID()
            accountRepo.save(
                Account(
                    id = UUID.randomUUID(),
                    memberId = hikerId,
                    email = "hiker.report@cairn.ca",
                    passwordHash = PasswordHash("hash-hiker"),
                    active = true,
                    initialRoles = setOf(Role.HIKER)
                )
            )

            return Triple(reportingFacade, hikeRepo, Triple(trail, adminId, hikerId))
        }

        private fun sampleHike(
            trailId: UUID,
            startDate: LocalDate,
            status: HikeStatus,
            registrations: List<Registration> = emptyList()
        ): Hike = Hike(
            id = UUID.randomUUID(),
            trailId = trailId,
            hikeLeaderId = UUID.randomUUID(),
            title = "Randonnée $status $startDate",
            description = "Description test",
            difficulty = DifficultyLevel.INTERMEDIATE,
            schedule = HikeSchedule(
                startDateTime = startDate.atTime(9, 0),
                registrationDeadline = startDate.minusDays(2).atTime(18, 0),
                duration = Duration.ofMinutes(120)
            ),
            capacity = Capacity(10),
            meetingPoint = MeetingPoint(45.50, -75.90),
            status = status,
            cancellationReason = if (status == HikeStatus.CANCELLED) CancellationReason("Météo") else null,
            initialRegistrations = registrations
        )

        @Test
        fun `DateRange refuse une date de fin anterieure a la date de debut et verifie les bornes inclusives`() {
            assertThrows(DomainException::class.java) {
                DateRange(LocalDate.of(2026, 10, 10), LocalDate.of(2026, 10, 9))
            }

            val range = DateRange(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31))
            assertTrue(range.contains(LocalDate.of(2026, 10, 1)))
            assertTrue(range.contains(LocalDate.of(2026, 10, 31)))
            assertFalse(range.contains(LocalDate.of(2026, 9, 30)))
            assertFalse(range.contains(LocalDate.of(2026, 11, 1)))
        }

        @Test
        fun `ReportingFacadeImpl refuse un acteur non administrateur et un sentier inconnu`() {
            val (reportingFacade, _, ids) = createReportingFixture()
            val (trail, adminId, hikerId) = ids
            val period = DateRange(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 11, 30))

            assertThrows(DomainException::class.java) {
                reportingFacade.generateTrailUsageReport(trail.nccId, period, requestedBy = hikerId)
            }
            assertThrows(EntityNotFoundException::class.java) {
                reportingFacade.generateTrailUsageReport("NCC-INCONNU", period, requestedBy = adminId)
            }
        }

        @Test
        fun `ReportingFacadeImpl calcule exactement les statistiques HL3-06 par statut et exclut les participants des sorties annulees`() {
            val (reportingFacade, hikeRepo, ids) = createReportingFixture()
            val (trail, adminId, _) = ids
            val otherTrailId = UUID.randomUUID()
            val now = LocalDateTime.of(2026, 10, 1, 9, 0)

            // 1. OPEN dans la période : 2 CONFIRMED + 1 WAITLISTED + 1 CANCELLED -> 2 participants comptés
            hikeRepo.save(
                sampleHike(
                    trailId = trail.id,
                    startDate = LocalDate.of(2026, 10, 5),
                    status = HikeStatus.OPEN,
                    registrations = listOf(
                        Registration(UUID.randomUUID(), UUID.randomUUID(), now, 1L, RegistrationStatus.CONFIRMED),
                        Registration(UUID.randomUUID(), UUID.randomUUID(), now, 2L, RegistrationStatus.CONFIRMED),
                        Registration(UUID.randomUUID(), UUID.randomUUID(), now, 3L, RegistrationStatus.WAITLISTED),
                        Registration(UUID.randomUUID(), UUID.randomUUID(), now, 4L, RegistrationStatus.CANCELLED)
                    )
                )
            )
            // 2. COMPLETED dans la période : 3 CONFIRMED -> 3 participants comptés
            hikeRepo.save(
                sampleHike(
                    trailId = trail.id,
                    startDate = LocalDate.of(2026, 10, 20),
                    status = HikeStatus.COMPLETED,
                    registrations = listOf(
                        Registration(UUID.randomUUID(), UUID.randomUUID(), now, 1L, RegistrationStatus.CONFIRMED),
                        Registration(UUID.randomUUID(), UUID.randomUUID(), now, 2L, RegistrationStatus.CONFIRMED),
                        Registration(UUID.randomUUID(), UUID.randomUUID(), now, 3L, RegistrationStatus.CONFIRMED)
                    )
                )
            )
            // 3. CANCELLED dans la période : ses inscriptions ne doivent PAS compter dans totalParticipantsCount
            hikeRepo.save(
                sampleHike(
                    trailId = trail.id,
                    startDate = LocalDate.of(2026, 10, 25),
                    status = HikeStatus.CANCELLED,
                    registrations = listOf(
                        Registration(UUID.randomUUID(), UUID.randomUUID(), now, 1L, RegistrationStatus.CONFIRMED)
                    )
                )
            )
            // 4. SUSPENDED_NO_LEADER dans la période : 1 CONFIRMED
            hikeRepo.save(
                sampleHike(
                    trailId = trail.id,
                    startDate = LocalDate.of(2026, 10, 31),
                    status = HikeStatus.SUSPENDED_NO_LEADER,
                    registrations = listOf(
                        Registration(UUID.randomUUID(), UUID.randomUUID(), now, 1L, RegistrationStatus.CONFIRMED)
                    )
                )
            )
            // 5. Hors période et autre sentier -> doivent être exclus
            hikeRepo.save(sampleHike(trail.id, LocalDate.of(2026, 11, 1), HikeStatus.OPEN))
            hikeRepo.save(sampleHike(otherTrailId, LocalDate.of(2026, 10, 15), HikeStatus.OPEN))

            val period = DateRange(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31))
            val report = reportingFacade.generateTrailUsageReport(trail.nccId, period, requestedBy = adminId)

            assertEquals(trail.id, report.trailId)
            assertEquals("NCC-TEST-01", report.trailNccId)
            assertEquals(4, report.totalHikesCount)
            assertEquals(1, report.activeOrClosedHikesCount)
            assertEquals(1, report.completedHikesCount)
            assertEquals(1, report.cancelledHikesCount)
            assertEquals(1, report.suspendedHikesCount)
            assertEquals(6, report.totalParticipantsCount)
            assertEquals(LocalDateTime.of(2026, 11, 15, 10, 0), report.generatedAt)
        }

        @Test
        fun `ReportingFacadeImpl retourne des compteurs a zero lorsqu'aucune randonnee ne correspond a la periode`() {
            val (reportingFacade, _, ids) = createReportingFixture()
            val (trail, adminId, _) = ids
            val emptyPeriod = DateRange(LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 31))

            val report = reportingFacade.generateTrailUsageReport(trail.id.toString(), emptyPeriod, requestedBy = adminId)

            assertEquals(0, report.totalHikesCount)
            assertEquals(0, report.totalParticipantsCount)
            assertEquals(0, report.cancelledHikesCount)
            assertEquals(0, report.activeOrClosedHikesCount)
            assertEquals(0, report.completedHikesCount)
            assertEquals(0, report.suspendedHikesCount)
        }
    }

    @Nested
    @DisplayName("UC10 / UC11 — Tests unitaires de SignInImpl, SignOutImpl, JwtTokenService et BCryptPasswordHasher")
    inner class AuthAndJwtUnitTests {

        private val clock = MutableClock(LocalDateTime.of(2026, 11, 15, 10, 0))
        private val hasher = BCryptPasswordHasher()

        private fun createAuthFixture(
            tokenExpirationSeconds: Long = 3600L
        ): Triple<SignInImpl, SignOutImpl, Triple<InMemoryMemberRepository, InMemoryAccountRepository, JwtTokenService>> {
            val memberRepo = InMemoryMemberRepository()
            val accountRepo = InMemoryAccountRepository()
            val invitationRepo = InMemoryInvitationRepository()
            val events = StubDomainEventPublisher()

            val identityFacade = IdentityFacadeImpl(
                invitationRepository = invitationRepo,
                accountRepository = accountRepo,
                accountFactory = StubAccountFactory(),
                eventPublisher = events,
                clock = clock
            )
            val memberFacade = MemberFacadeImpl(
                memberRepository = memberRepo,
                memberFactory = StubMemberFactory(),
                certificationFactory = StubCertificationFactory(),
                identityFacade = identityFacade,
                registrationPolicy = MemberRegistrationPolicy(),
                eventPublisher = events,
                clock = clock
            )
            val tokenService = JwtTokenService(
                objectMapper = objectMapper,
                secret = "Test-Secret-Key-CAR-HMS-2026",
                expirationSeconds = tokenExpirationSeconds
            )
            val signIn = SignInImpl(
                identityFacade = identityFacade,
                memberFacade = memberFacade,
                passwordHasher = hasher,
                tokenService = tokenService,
                clock = clock
            )
            val signOut = SignOutImpl(tokenService)
            return Triple(signIn, signOut, Triple(memberRepo, accountRepo, tokenService))
        }

        private fun seedMemberAndAccount(
            memberRepo: InMemoryMemberRepository,
            accountRepo: InMemoryAccountRepository,
            email: String,
            password: String,
            roles: Set<Role>,
            active: Boolean = true,
            certification: LeaderCertification? = null
        ): Pair<Member, Account> {
            val member = Member(
                id = UUID.randomUUID(),
                firstName = "Manassé",
                lastName = "Biaya",
                birthDate = LocalDate.of(2000, 3, 15),
                email = email,
                phone = "613-555-0400",
                address = Address("10 Rue King Edward", "Ottawa", "ON", "K1N 6N5"),
                emergencyContact = EmergencyContact("Contact Urgence", "613-555-0401"),
                legalGuardian = null,
                liabilityWaiver = LiabilityWaiver(LocalDateTime.of(2026, 1, 1, 9, 0)),
                status = MembershipStatus.ACTIVE,
                skillLevel = SkillLevel.ADVANCED,
                leaderCertification = certification
            )
            val account = Account(
                id = UUID.randomUUID(),
                memberId = member.id,
                email = email,
                passwordHash = PasswordHash(hasher.encode(password)),
                active = active,
                initialRoles = roles
            )
            memberRepo.save(member)
            accountRepo.save(account)
            return member to account
        }

        @Test
        fun `SignInImpl refuse identifiants vides, inconnus, mot de passe errone ou compte desactive`() {
            val (signIn, _, repos) = createAuthFixture()
            val (memberRepo, accountRepo, _) = repos
            seedMemberAndAccount(memberRepo, accountRepo, "actif@cairn.ca", "Secret123!", setOf(Role.HIKER), active = true)
            seedMemberAndAccount(memberRepo, accountRepo, "inactif@cairn.ca", "Secret123!", setOf(Role.HIKER), active = false)

            assertThrows(DomainException::class.java) { signIn.signIn(SignInDto("", "Secret123!")) }
            assertThrows(DomainException::class.java) { signIn.signIn(SignInDto("actif@cairn.ca", "   ")) }
            assertThrows(DomainException::class.java) { signIn.signIn(SignInDto("inconnu@cairn.ca", "Secret123!")) }
            assertThrows(DomainException::class.java) { signIn.signIn(SignInDto("actif@cairn.ca", "MauvaisMdp!")) }
            assertThrows(DomainException::class.java) { signIn.signIn(SignInDto("inactif@cairn.ca", "Secret123!")) }
        }

        @Test
        fun `SignInImpl expose correctement l'etat de certification valide ou expiree dans AuthSessionDto`() {
            val (signIn, _, repos) = createAuthFixture()
            val (memberRepo, accountRepo, _) = repos

            val validCert = LeaderCertification(
                certificationNumber = "CERT-VALID",
                issuedAt = LocalDate.of(2026, 1, 1),
                expiresAt = LocalDate.of(2027, 1, 1),
                maximumLevel = SkillLevel.EXPERT
            )
            val expiredCert = LeaderCertification(
                certificationNumber = "CERT-EXP",
                issuedAt = LocalDate.of(2025, 1, 1),
                expiresAt = LocalDate.of(2026, 11, 14),
                maximumLevel = SkillLevel.INTERMEDIATE
            )
            seedMemberAndAccount(memberRepo, accountRepo, "chef.ok@cairn.ca", "Orga123!", setOf(Role.HIKER, Role.HIKE_LEADER), certification = validCert)
            seedMemberAndAccount(memberRepo, accountRepo, "chef.ko@cairn.ca", "Orga123!", setOf(Role.HIKER, Role.HIKE_LEADER), certification = expiredCert)

            val okSession = signIn.signIn(SignInDto("chef.ok@cairn.ca", "Orga123!"))
            assertTrue(okSession.certifiedLeader)
            assertEquals(SkillLevel.EXPERT, okSession.maxOrganizerLevel)
            assertTrue(okSession.roles.contains(Role.HIKE_LEADER))

            val expiredSession = signIn.signIn(SignInDto("chef.ko@cairn.ca", "Orga123!"))
            assertFalse(expiredSession.certifiedLeader)
            assertNull(expiredSession.maxOrganizerLevel)
        }

        @Test
        fun `SignInImpl getSession retourne la session d'un compte actif et refuse un compte desactive ou inconnu`() {
            val (signIn, _, repos) = createAuthFixture()
            val (memberRepo, accountRepo, _) = repos
            val (activeMember, _) = seedMemberAndAccount(memberRepo, accountRepo, "me@cairn.ca", "Pass123!", setOf(Role.HIKER), active = true)
            val (disabledMember, _) = seedMemberAndAccount(memberRepo, accountRepo, "off@cairn.ca", "Pass123!", setOf(Role.HIKER), active = false)

            val session = signIn.getSession(activeMember.id, "jwt-courant")
            assertEquals(activeMember.id, session.memberId)
            assertEquals("jwt-courant", session.token)

            assertThrows(DomainException::class.java) { signIn.getSession(disabledMember.id, "jwt") }
            assertThrows(DomainException::class.java) { signIn.getSession(UUID.randomUUID(), "jwt") }
        }

        @Test
        fun `SignOutImpl revoque immediatement le jeton JWT et JwtTokenService rejette tout jeton altere`() {
            val (signIn, signOut, repos) = createAuthFixture()
            val (memberRepo, accountRepo, tokenService) = repos
            seedMemberAndAccount(memberRepo, accountRepo, "logout@cairn.ca", "Pass123!", setOf(Role.HIKER, Role.ADMIN))

            val session = signIn.signIn(SignInDto("logout@cairn.ca", "Pass123!"))
            val parsed = tokenService.parseToken(session.token)
            assertNotNull(parsed)
            assertEquals("logout@cairn.ca", parsed!!.email)
            assertTrue(parsed.roles.contains(Role.ADMIN))

            // Altération de la signature -> rejetée
            assertNull(tokenService.parseToken(session.token + "x"))
            assertNull(tokenService.parseToken("jeton.malforme"))

            // Déconnexion -> révocation immédiate
            assertTrue(signOut.signOut(SignOutDto(session.token)))
            assertTrue(tokenService.isRevoked(session.token))
            assertNull(tokenService.parseToken(session.token))
        }

        @Test
        fun `JwtTokenService rejette un jeton expire`() {
            val (signIn, _, repos) = createAuthFixture(tokenExpirationSeconds = -5L)
            val (memberRepo, accountRepo, tokenService) = repos
            seedMemberAndAccount(memberRepo, accountRepo, "exp@cairn.ca", "Pass123!", setOf(Role.HIKER))

            val session = signIn.signIn(SignInDto("exp@cairn.ca", "Pass123!"))
            assertNull(tokenService.parseToken(session.token))
        }
    }

    @Nested
    @DisplayName("Contrôle d'accès par rôles (Spring Security + MockMvc) et endpoints UC10/UC11/UC12")
    inner class RoleBasedAccessControlIntegrationTests {

        @Test
        fun `visiteur anonyme autorise sur routes publiques mais refuse (401) sur toutes les routes protegees`() {
            mockMvc.perform(get("/api/health")).andExpect(status().isOk)
            mockMvc.perform(get("/api/trails")).andExpect(status().isOk)
            mockMvc.perform(get("/api/hikes")).andExpect(status().isOk)

            mockMvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized)
            mockMvc.perform(post("/api/auth/signout")).andExpect(status().isUnauthorized)
            mockMvc.perform(get("/api/hikes/manage")).andExpect(status().isUnauthorized)
            mockMvc.perform(get("/api/members/me/registrations")).andExpect(status().isUnauthorized)
            mockMvc.perform(get("/api/invitations")).andExpect(status().isUnauthorized)
            mockMvc.perform(post("/api/admin/trails/sync")).andExpect(status().isUnauthorized)
        }

        @Test
        fun `randonneur (ROLE_HIKER) accede a son profil mais est bloque (403) sur les routes organisateur et admin`() {
            val hikerToken = login("randonneur@cairn.ca", "Hiker2026!")

            mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer $hikerToken"))
                .andExpect(status().isOk)
            mockMvc.perform(get("/api/members/me").header("Authorization", "Bearer $hikerToken"))
                .andExpect(status().isOk)
            mockMvc.perform(get("/api/members/me/registrations").header("Authorization", "Bearer $hikerToken"))
                .andExpect(status().isOk)

            // Routes organisateur -> 403
            mockMvc.perform(get("/api/hikes/manage").header("Authorization", "Bearer $hikerToken"))
                .andExpect(status().isForbidden)
            mockMvc.perform(
                post("/api/hikes")
                    .header("Authorization", "Bearer $hikerToken")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{}")
            ).andExpect(status().isForbidden)

            // Routes administrateur -> 403
            mockMvc.perform(get("/api/invitations").header("Authorization", "Bearer $hikerToken"))
                .andExpect(status().isForbidden)
            mockMvc.perform(
                get("/api/reports/trail-usage?trailId=NCC-GP-62&startDate=2026-01-01&endDate=2027-12-31")
                    .header("Authorization", "Bearer $hikerToken")
            ).andExpect(status().isForbidden)
            mockMvc.perform(post("/api/admin/trails/sync").header("Authorization", "Bearer $hikerToken"))
                .andExpect(status().isForbidden)
        }

        @Test
        fun `organisateur (ROLE_HIKE_LEADER) accede a la gestion de ses randonnees mais est bloque (403) sur l'administration et UC12`() {
            val organizerToken = login("organisateur@cairn.ca", "Orga2026!")

            mockMvc.perform(get("/api/hikes/manage").header("Authorization", "Bearer $organizerToken"))
                .andExpect(status().isOk)

            mockMvc.perform(get("/api/members").header("Authorization", "Bearer $organizerToken"))
                .andExpect(status().isForbidden)
            mockMvc.perform(get("/api/invitations").header("Authorization", "Bearer $organizerToken"))
                .andExpect(status().isForbidden)
            mockMvc.perform(
                get("/api/reports/trail-usage?trailId=NCC-GP-62&startDate=2026-01-01&endDate=2027-12-31")
                    .header("Authorization", "Bearer $organizerToken")
            ).andExpect(status().isForbidden)
            mockMvc.perform(post("/api/admin/scheduler/close-due").header("Authorization", "Bearer $organizerToken"))
                .andExpect(status().isForbidden)
        }

        @Test
        fun `administrateur (ROLE_ADMIN) accede a tous les endpoints admin et UC12 valide periode (400) et sentier (404)`() {
            val adminToken = login("admin@cairn.ca", "Admin2026!")

            mockMvc.perform(get("/api/members").header("Authorization", "Bearer $adminToken"))
                .andExpect(status().isOk)
            mockMvc.perform(get("/api/invitations").header("Authorization", "Bearer $adminToken"))
                .andExpect(status().isOk)
            mockMvc.perform(get("/api/hikes/manage").header("Authorization", "Bearer $adminToken"))
                .andExpect(status().isOk)

            // UC12 : période inversée -> 400 Bad Request
            mockMvc.perform(
                get("/api/reports/trail-usage?trailId=NCC-GP-62&startDate=2026-12-31&endDate=2026-01-01")
                    .header("Authorization", "Bearer $adminToken")
            ).andExpect(status().isBadRequest)

            // UC12 : sentier inconnu -> 404 Not Found
            mockMvc.perform(
                get("/api/reports/trail-usage?trailId=NCC-INEXISTANT&startDate=2026-01-01&endDate=2027-12-31")
                    .header("Authorization", "Bearer $adminToken")
            ).andExpect(status().isNotFound)

            // UC12 : requête valide -> 200 OK avec statistiques cohérentes
            val start = LocalDate.now().minusDays(30)
            val end = LocalDate.now().plusDays(30)
            val res = mockMvc.perform(
                get("/api/reports/trail-usage?trailId=NCC-GP-62&startDate=$start&endDate=$end")
                    .header("Authorization", "Bearer $adminToken")
            ).andExpect(status().isOk).andReturn()
            val json = objectMapper.readTree(res.response.contentAsString)
            assertEquals("NCC-GP-62", json.path("trailNccId").asText())
            assertTrue(json.path("cancelledHikesCount").asInt() >= 1)
        }

        @Test
        fun `UC10 refuse un mauvais mot de passe (400), rejette un jeton altere (401) et UC11 invalide la session`() {
            val badLogin = objectMapper.writeValueAsString(mapOf("email" to "chloe@cairn.ca", "password" to "FauxMotDePasse!"))
            mockMvc.perform(
                post("/api/auth/signin")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(badLogin)
            ).andExpect(status().isBadRequest)

            mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer jeton.invalide.signature"))
                .andExpect(status().isUnauthorized)

            val token = login("chloe@cairn.ca", "Hiker2026!")
            mockMvc.perform(post("/api/auth/signout").header("Authorization", "Bearer $token"))
                .andExpect(status().isOk)
            mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer $token"))
                .andExpect(status().isUnauthorized)
        }
    }
}
