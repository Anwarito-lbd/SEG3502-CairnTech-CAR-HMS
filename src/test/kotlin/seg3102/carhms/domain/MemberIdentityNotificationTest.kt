package seg3102.carhms.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import seg3102.carhms.application.services.EmailService
import seg3102.carhms.domain.common.DomainException
import seg3102.carhms.domain.hike.valueobjects.MeetingPoint
import seg3102.carhms.domain.identity.entities.Account
import seg3102.carhms.domain.identity.entities.InvitationCode
import seg3102.carhms.domain.identity.events.AccountOpened
import seg3102.carhms.domain.identity.events.InvitationCodeUsed
import seg3102.carhms.domain.identity.facade.IdentityFacadeImpl
import seg3102.carhms.domain.identity.valueobjects.PasswordHash
import seg3102.carhms.domain.identity.valueobjects.Role
import seg3102.carhms.domain.member.entities.LeaderCertification
import seg3102.carhms.domain.member.entities.Member
import seg3102.carhms.domain.member.events.LeaderCertificationAssigned
import seg3102.carhms.domain.member.events.MemberRegistered
import seg3102.carhms.domain.member.facade.MemberFacadeImpl
import seg3102.carhms.domain.member.services.MemberRegistrationPolicy
import seg3102.carhms.domain.member.valueobjects.Address
import seg3102.carhms.domain.member.valueobjects.EmergencyContact
import seg3102.carhms.domain.member.valueobjects.LegalGuardian
import seg3102.carhms.domain.member.valueobjects.LiabilityWaiver
import seg3102.carhms.domain.member.valueobjects.MembershipStatus
import seg3102.carhms.domain.member.valueobjects.SkillLevel
import seg3102.carhms.domain.notification.entities.Notification
import seg3102.carhms.domain.notification.events.NotificationFailed
import seg3102.carhms.domain.notification.events.NotificationSent
import seg3102.carhms.domain.notification.events.ReminderSent
import seg3102.carhms.domain.notification.facade.NotificationFacadeImpl
import seg3102.carhms.domain.notification.services.NotificationMessageComposer
import seg3102.carhms.domain.notification.valueobjects.EmailMessage
import seg3102.carhms.domain.notification.valueobjects.NotificationStatus
import seg3102.carhms.domain.notification.valueobjects.NotificationType
import seg3102.carhms.domain.notification.valueobjects.WeatherForecast
import seg3102.carhms.domain.trail.valueobjects.DifficultyLevel
import seg3102.carhms.stubs.InMemoryAccountRepository
import seg3102.carhms.stubs.InMemoryInvitationRepository
import seg3102.carhms.stubs.InMemoryMemberRepository
import seg3102.carhms.stubs.InMemoryNotificationRepository
import seg3102.carhms.stubs.MutableClock
import seg3102.carhms.stubs.StubAccountFactory
import seg3102.carhms.stubs.StubCertificationFactory
import seg3102.carhms.stubs.StubDomainEventPublisher
import seg3102.carhms.stubs.StubEmailService
import seg3102.carhms.stubs.StubMemberFactory
import seg3102.carhms.stubs.StubNotificationFactory
import seg3102.carhms.stubs.StubWeatherPort
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

@DisplayName("Tests unitaires AQ des sous-domaines member, identity et notification")
class MemberIdentityNotificationTest {

    private val defaultAddress = Address("123 rue Laurier", "Ottawa", "ON", "K1N 6N5")
    private val defaultEmergency = EmergencyContact("Marc Tremblay", "613-555-0199")
    private val defaultWaiver = LiabilityWaiver(LocalDateTime.of(2026, 10, 15, 10, 0))

    private fun buildValidMember(
        email: String = "alice@cairn.ca",
        skillLevel: SkillLevel = SkillLevel.BEGINNER,
        status: MembershipStatus = MembershipStatus.ACTIVE
    ): Member = Member(
        id = UUID.randomUUID(),
        firstName = "Alice",
        lastName = "Dupont",
        birthDate = LocalDate.of(1998, 5, 12),
        email = email,
        phone = "613-555-0100",
        address = defaultAddress,
        emergencyContact = defaultEmergency,
        legalGuardian = null,
        liabilityWaiver = defaultWaiver,
        status = status,
        skillLevel = skillLevel
    )

    @Nested
    @DisplayName("Sous-domaine member : Member, MemberRegistrationPolicy et LeaderCertification")
    inner class MemberDomainTests {

        private val policy = MemberRegistrationPolicy()
        private val today = LocalDate.of(2026, 10, 15)

        @Test
        fun `refuse la creation d'un membre si le nom, le courriel ou le telephone est invalide`() {
            assertThrows(DomainException::class.java) {
                Member(
                    id = UUID.randomUUID(),
                    firstName = "   ",
                    lastName = "Dupont",
                    birthDate = LocalDate.of(1995, 1, 1),
                    email = "alice@cairn.ca",
                    phone = "613-555-0100",
                    address = defaultAddress,
                    emergencyContact = defaultEmergency,
                    legalGuardian = null,
                    liabilityWaiver = defaultWaiver
                )
            }
            assertThrows(DomainException::class.java) {
                Member(
                    id = UUID.randomUUID(),
                    firstName = "Alice",
                    lastName = "Dupont",
                    birthDate = LocalDate.of(1995, 1, 1),
                    email = "courriel-invalide",
                    phone = "613-555-0100",
                    address = defaultAddress,
                    emergencyContact = defaultEmergency,
                    legalGuardian = null,
                    liabilityWaiver = defaultWaiver
                )
            }
            assertThrows(DomainException::class.java) {
                Member(
                    id = UUID.randomUUID(),
                    firstName = "Alice",
                    lastName = "Dupont",
                    birthDate = LocalDate.of(1995, 1, 1),
                    email = "alice@cairn.ca",
                    phone = "",
                    address = defaultAddress,
                    emergencyContact = defaultEmergency,
                    legalGuardian = null,
                    liabilityWaiver = defaultWaiver
                )
            }
        }

        @Test
        fun `valide les invariants des objets-valeurs Address, EmergencyContact et LegalGuardian`() {
            assertThrows(DomainException::class.java) { Address("") }
            assertThrows(DomainException::class.java) { Address.parse("   ") }
            assertThrows(DomainException::class.java) { EmergencyContact("", "613-555-0101") }
            assertThrows(DomainException::class.java) { EmergencyContact("Paul", "  ") }
            assertThrows(DomainException::class.java) { LegalGuardian("   ") }
        }

        @Test
        fun `refuse l'enregistrement d'un mineur sans tuteur legal`() {
            val minorBirthDate = today.minusYears(16)

            assertThrows(DomainException::class.java) {
                policy.validate(
                    birthDate = minorBirthDate,
                    waiverAccepted = true,
                    legalGuardianName = null,
                    today = today
                )
            }
            assertThrows(DomainException::class.java) {
                policy.validate(
                    birthDate = minorBirthDate,
                    waiverAccepted = true,
                    legalGuardianName = "   ",
                    today = today
                )
            }
        }

        @Test
        fun `accepte un mineur avec tuteur legal et un majeur sans tuteur legal`() {
            val guardian = policy.validate(
                birthDate = today.minusYears(16),
                waiverAccepted = true,
                legalGuardianName = "  Sophie Martin  ",
                today = today
            )
            assertEquals(LegalGuardian("Sophie Martin"), guardian)

            val noGuardian = policy.validate(
                birthDate = today.minusYears(22),
                waiverAccepted = true,
                legalGuardianName = null,
                today = today
            )
            assertNull(noGuardian)
        }

        @Test
        fun `refuse une decharge non acceptee ou une date de naissance future`() {
            assertThrows(DomainException::class.java) {
                policy.validate(
                    birthDate = today.minusYears(25),
                    waiverAccepted = false,
                    legalGuardianName = null,
                    today = today
                )
            }
            assertThrows(DomainException::class.java) {
                policy.validate(
                    birthDate = today.plusDays(1),
                    waiverAccepted = true,
                    legalGuardianName = null,
                    today = today
                )
            }
        }

        @Test
        fun `valide les transitions de profil, statut d'adhesion et regles de niveau SkillLevel`() {
            val member = buildValidMember(skillLevel = SkillLevel.INTERMEDIATE)
            assertTrue(member.isActive())
            assertEquals("Alice Dupont", member.fullName())

            val changed = member.updateProfile(
                firstName = " Alice ",
                lastName = " Gagnon ",
                phone = " 613-555-0200 ",
                address = defaultAddress,
                emergencyContact = defaultEmergency,
                skillLevel = SkillLevel.BEGINNER
            )
            assertTrue(changed)
            assertEquals("Alice Gagnon", member.fullName())
            assertEquals(SkillLevel.BEGINNER, member.skillLevel)

            member.updateMembershipStatus(MembershipStatus.SUSPENDED)
            assertFalse(member.isActive())

            // Regle D <= L + 1 et niveau certifie >= D
            assertTrue(SkillLevel.BEGINNER.canAttempt(DifficultyLevel.INTERMEDIATE))
            assertFalse(SkillLevel.BEGINNER.canAttempt(DifficultyLevel.ADVANCED))
            assertTrue(SkillLevel.ADVANCED.canLead(DifficultyLevel.ADVANCED))
            assertFalse(SkillLevel.INTERMEDIATE.canLead(DifficultyLevel.ADVANCED))
        }

        @Test
        fun `valide les invariants et la periode de validite de LeaderCertification`() {
            val issued = LocalDate.of(2026, 1, 1)
            val expires = LocalDate.of(2026, 12, 31)

            assertThrows(DomainException::class.java) {
                LeaderCertification("   ", issued, expires, SkillLevel.ADVANCED)
            }
            assertThrows(DomainException::class.java) {
                LeaderCertification("CERT-001", issued, issued, SkillLevel.ADVANCED)
            }
            assertThrows(DomainException::class.java) {
                LeaderCertification("CERT-001", expires, issued, SkillLevel.ADVANCED)
            }

            val cert = LeaderCertification("CERT-2026-01", issued, expires, SkillLevel.ADVANCED)
            assertFalse(cert.isValidOn(issued.minusDays(1)))
            assertTrue(cert.isValidOn(issued))
            assertTrue(cert.isValidOn(LocalDate.of(2026, 6, 15)))
            assertTrue(cert.isValidOn(expires))
            assertFalse(cert.isValidOn(expires.plusDays(1)))
        }

        @Test
        fun `garantit la coherence atomique HM10 et l'autorisation admin dans MemberFacadeImpl`() {
            val clock = MutableClock(LocalDateTime.of(2026, 10, 15, 10, 0))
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

            // Compte deja existant pour ce courriel -> openAccount echoue -> rollback du membre (HM10)
            val email = "dup@cairn.ca"
            invitationRepo.save(
                InvitationCode(
                    id = UUID.randomUUID(),
                    code = "INV-ROLLBACK",
                    email = email,
                    issuedAt = LocalDateTime.of(2026, 10, 1, 9, 0)
                )
            )
            accountRepo.save(
                Account(
                    id = UUID.randomUUID(),
                    memberId = UUID.randomUUID(),
                    email = email,
                    passwordHash = PasswordHash("hash-existant")
                )
            )

            assertThrows(DomainException::class.java) {
                memberFacade.registerHiker(
                    invitationCode = "INV-ROLLBACK",
                    email = email,
                    firstName = "Jean",
                    lastName = "Roy",
                    phone = "613-555-0140",
                    address = defaultAddress,
                    birthDate = LocalDate.of(1995, 3, 10),
                    emergencyContact = defaultEmergency,
                    skillLevel = SkillLevel.BEGINNER,
                    liabilityWaiverAccepted = true,
                    legalGuardianName = null,
                    passwordHashRaw = "hash-nouveau"
                )
            }
            assertNull(memberRepo.findByEmail(email))
            assertTrue(events.events.none { it is MemberRegistered })

            // Attribution de certification reservee a un administrateur et non expiree
            val hiker = buildValidMember(email = "leader@cairn.ca")
            memberRepo.save(hiker)
            accountRepo.save(
                Account(
                    id = UUID.randomUUID(),
                    memberId = hiker.id,
                    email = hiker.email,
                    passwordHash = PasswordHash("hash-leader"),
                    initialRoles = setOf(Role.HIKER)
                )
            )
            val adminId = UUID.randomUUID()
            accountRepo.save(
                Account(
                    id = UUID.randomUUID(),
                    memberId = adminId,
                    email = "admin@cairn.ca",
                    passwordHash = PasswordHash("hash-admin"),
                    initialRoles = setOf(Role.ADMIN)
                )
            )

            assertThrows(DomainException::class.java) {
                memberFacade.assignLeaderCertification(
                    memberId = hiker.id,
                    certificationNumber = "CERT-NON-ADMIN",
                    issuedAt = LocalDate.of(2026, 1, 1),
                    expiresAt = LocalDate.of(2027, 1, 1),
                    maximumLevel = SkillLevel.ADVANCED,
                    approvedBy = hiker.id
                )
            }
            assertThrows(DomainException::class.java) {
                memberFacade.assignLeaderCertification(
                    memberId = hiker.id,
                    certificationNumber = "CERT-EXPIRED",
                    issuedAt = LocalDate.of(2025, 1, 1),
                    expiresAt = LocalDate.of(2026, 10, 14),
                    maximumLevel = SkillLevel.ADVANCED,
                    approvedBy = adminId
                )
            }

            memberFacade.assignLeaderCertification(
                memberId = hiker.id,
                certificationNumber = "CERT-OK",
                issuedAt = LocalDate.of(2026, 1, 1),
                expiresAt = LocalDate.of(2027, 12, 31),
                maximumLevel = SkillLevel.ADVANCED,
                approvedBy = adminId
            )
            assertEquals("CERT-OK", memberFacade.getLeaderCertification(hiker.id)?.certificationNumber)
            assertTrue(accountRepo.findByMemberId(hiker.id)!!.hasRole(Role.HIKE_LEADER))
            assertTrue(events.events.any { it is LeaderCertificationAssigned })
        }
    }

    @Nested
    @DisplayName("Sous-domaine identity : InvitationCode, Account et IdentityFacadeImpl")
    inner class IdentityDomainTests {

        @Test
        fun `valide les invariants d'InvitationCode et refuse toute reutilisation`() {
            val issuedAt = LocalDateTime.of(2026, 10, 1, 8, 0)

            assertThrows(DomainException::class.java) {
                InvitationCode(UUID.randomUUID(), "  ", "membre@cairn.ca", issuedAt)
            }
            assertThrows(DomainException::class.java) {
                InvitationCode(UUID.randomUUID(), "INV-001", "sans-arobase", issuedAt)
            }

            val invitation = InvitationCode(UUID.randomUUID(), "INV-2026-01", "Alice@Cairn.ca", issuedAt)
            assertTrue(invitation.isValid("  alice@cairn.ca "))
            assertFalse(invitation.isValid("autre@cairn.ca"))

            invitation.markAsUsed()
            assertTrue(invitation.used)
            assertFalse(invitation.isValid("alice@cairn.ca"))

            // Code d'invitation reutilise refuse
            assertThrows(DomainException::class.java) {
                invitation.markAsUsed()
            }
        }

        @Test
        fun `exige au moins un role, un courriel valide et un PasswordHash non vide sur Account`() {
            assertThrows(DomainException::class.java) { PasswordHash("   ") }

            assertThrows(DomainException::class.java) {
                Account(
                    id = UUID.randomUUID(),
                    memberId = UUID.randomUUID(),
                    email = "alice@cairn.ca",
                    passwordHash = PasswordHash("sha256:abc"),
                    initialRoles = emptySet()
                )
            }
            assertThrows(DomainException::class.java) {
                Account(
                    id = UUID.randomUUID(),
                    memberId = UUID.randomUUID(),
                    email = "invalide",
                    passwordHash = PasswordHash("sha256:abc")
                )
            }

            val account = Account(
                id = UUID.randomUUID(),
                memberId = UUID.randomUUID(),
                email = "alice@cairn.ca",
                passwordHash = PasswordHash("sha256:abc"),
                active = false,
                initialRoles = setOf(Role.HIKER)
            )
            assertFalse(account.active)
            account.activate()
            assertTrue(account.active)
            assertTrue(account.hasRole(Role.HIKER))
            assertFalse(account.hasRole(Role.HIKE_LEADER))

            account.assignRole(Role.HIKE_LEADER)
            assertTrue(account.hasRole(Role.HIKE_LEADER))
        }

        @Test
        fun `ouvre le compte, consomme le code et publie les evenements via IdentityFacadeImpl`() {
            val clock = MutableClock(LocalDateTime.of(2026, 10, 15, 11, 0))
            val invitationRepo = InMemoryInvitationRepository()
            val accountRepo = InMemoryAccountRepository()
            val events = StubDomainEventPublisher()
            val facade = IdentityFacadeImpl(
                invitationRepository = invitationRepo,
                accountRepository = accountRepo,
                accountFactory = StubAccountFactory(),
                eventPublisher = events,
                clock = clock
            )

            invitationRepo.save(
                InvitationCode(
                    id = UUID.randomUUID(),
                    code = "INV-100",
                    email = "claire@cairn.ca",
                    issuedAt = LocalDateTime.of(2026, 10, 10, 9, 0)
                )
            )

            val memberId = UUID.randomUUID()
            val accountId = facade.openAccount(
                memberId = memberId,
                email = "claire@cairn.ca",
                passwordHash = PasswordHash("hash-secret"),
                code = "INV-100"
            )

            val savedAccount = accountRepo.findById(accountId)
            assertNotNull(savedAccount)
            assertEquals(memberId, savedAccount!!.memberId)
            assertTrue(savedAccount.active)
            assertTrue(savedAccount.hasRole(Role.HIKER))
            assertTrue(invitationRepo.findByCode("INV-100")!!.used)
            assertTrue(events.events.any { it is AccountOpened })
            assertTrue(events.events.any { it is InvitationCodeUsed })

            // Reutilisation du meme code refusee
            assertThrows(DomainException::class.java) {
                facade.validateInvitation("INV-100", "claire@cairn.ca")
            }
            assertThrows(DomainException::class.java) {
                facade.openAccount(
                    memberId = UUID.randomUUID(),
                    email = "claire@cairn.ca",
                    passwordHash = PasswordHash("hash-autre"),
                    code = "INV-100"
                )
            }

            // Verification de isAdmin (actif + role ADMIN requis)
            val inactiveAdminMemberId = UUID.randomUUID()
            accountRepo.save(
                Account(
                    id = UUID.randomUUID(),
                    memberId = inactiveAdminMemberId,
                    email = "inactive-admin@cairn.ca",
                    passwordHash = PasswordHash("hash"),
                    active = false,
                    initialRoles = setOf(Role.ADMIN)
                )
            )
            assertFalse(facade.isAdmin(inactiveAdminMemberId))
            assertFalse(facade.isAdmin(memberId))
        }
    }

    @Nested
    @DisplayName("Sous-domaine notification : Notification, EmailMessage, WeatherForecast et NotificationFacadeImpl")
    inner class NotificationDomainTests {

        private val sampleEmail = EmailMessage(
            recipientEmail = "alice@cairn.ca",
            subject = "Confirmation d'inscription",
            body = "Votre inscription est confirmee."
        )

        @Test
        fun `valide les invariants d'EmailMessage et WeatherForecast`() {
            assertThrows(DomainException::class.java) {
                EmailMessage("invalide", "Sujet", "Corps")
            }
            assertThrows(DomainException::class.java) {
                EmailMessage("alice@cairn.ca", "   ", "Corps")
            }
            assertThrows(DomainException::class.java) {
                EmailMessage("alice@cairn.ca", "Sujet", "")
            }

            val now = LocalDateTime.of(2026, 10, 20, 9, 0)
            assertFalse(WeatherForecast(now, rainExpected = false, snowExpected = false).hasWarning())
            assertTrue(WeatherForecast(now, rainExpected = true, snowExpected = false).hasWarning())
            assertTrue(WeatherForecast(now, rainExpected = false, snowExpected = true).hasWarning())
        }

        @Test
        fun `verifie les transitions Notification PENDING vers SENT et PENDING vers FAILED ainsi que hikeId optionnel`() {
            val createdAt = LocalDateTime.of(2026, 10, 15, 12, 0)
            val sentAt = LocalDateTime.of(2026, 10, 15, 12, 1)

            // HM09 : hikeId optionnel (null autorise)
            val notificationSent = Notification(
                id = UUID.randomUUID(),
                recipientId = UUID.randomUUID(),
                hikeId = null,
                type = NotificationType.SKILL_LEVEL_WARNING,
                emailMessage = sampleEmail,
                createdAt = createdAt
            )
            assertEquals(NotificationStatus.PENDING, notificationSent.status)
            assertNull(notificationSent.sentAt)
            assertNull(notificationSent.hikeId)

            notificationSent.markAsSent(sentAt)
            assertEquals(NotificationStatus.SENT, notificationSent.status)
            assertEquals(sentAt, notificationSent.sentAt)

            val notificationFailed = Notification(
                id = UUID.randomUUID(),
                recipientId = UUID.randomUUID(),
                hikeId = UUID.randomUUID(),
                type = NotificationType.HIKE_REMINDER,
                emailMessage = sampleEmail,
                createdAt = createdAt
            )
            assertEquals(NotificationStatus.PENDING, notificationFailed.status)

            notificationFailed.markAsFailed()
            assertEquals(NotificationStatus.FAILED, notificationFailed.status)
            assertNull(notificationFailed.sentAt)
        }

        @Test
        fun `persiste FAILED et publie NotificationFailed si l'envoi courriel echoue`() {
            val clock = MutableClock(LocalDateTime.of(2026, 10, 15, 14, 0))
            val repo = InMemoryNotificationRepository()
            val events = StubDomainEventPublisher()
            val failingEmailService = object : EmailService {
                override fun send(message: EmailMessage) {
                    throw RuntimeException("Serveur SMTP indisponible")
                }
            }
            val facade = NotificationFacadeImpl(
                notificationFactory = StubNotificationFactory(),
                notificationRepository = repo,
                messageComposer = NotificationMessageComposer(),
                emailService = failingEmailService,
                weatherPort = StubWeatherPort(),
                eventPublisher = events,
                clock = clock
            )

            val memberId = UUID.randomUUID()
            val hikeId = UUID.randomUUID()
            facade.notifyPromotion(memberId, "alice@cairn.ca", hikeId, "Mont King")

            val saved = repo.findAll()
            assertEquals(1, saved.size)
            assertEquals(NotificationStatus.FAILED, saved.first().status)
            assertNull(saved.first().sentAt)
            assertTrue(events.events.any { it is NotificationFailed })
            assertTrue(events.events.none { it is NotificationSent })
        }

        @Test
        fun `envoie les rappels J-1 en statut SENT meme si le service meteo est indisponible`() {
            val clock = MutableClock(LocalDateTime.of(2026, 10, 19, 9, 0))
            val repo = InMemoryNotificationRepository()
            val emailService = StubEmailService()
            val weatherPort = StubWeatherPort().apply { unavailable = true }
            val events = StubDomainEventPublisher()
            val facade = NotificationFacadeImpl(
                notificationFactory = StubNotificationFactory(),
                notificationRepository = repo,
                messageComposer = NotificationMessageComposer(),
                emailService = emailService,
                weatherPort = weatherPort,
                eventPublisher = events,
                clock = clock
            )

            val hikeId = UUID.randomUUID()
            val p1 = UUID.randomUUID() to "p1@cairn.ca"
            val p2 = UUID.randomUUID() to "p2@cairn.ca"

            val summary = facade.sendReminder(
                hikeId = hikeId,
                hikeTitle = "Sentier Lac Pink",
                trailName = "Lac Pink",
                startDateTime = LocalDateTime.of(2026, 10, 20, 9, 0),
                meetingPoint = MeetingPoint(45.467, -75.811),
                participants = listOf(p1, p2)
            )

            assertEquals(2, summary.emailsSentCount)
            assertFalse(summary.weatherWarningIncluded)
            assertEquals(2, emailService.sentEmails.size)
            assertTrue(repo.findAll().all { it.status == NotificationStatus.SENT && it.sentAt != null })
            assertEquals(2, events.events.count { it is NotificationSent })
            assertEquals(1, events.events.count { it is ReminderSent })
        }
    }
}
