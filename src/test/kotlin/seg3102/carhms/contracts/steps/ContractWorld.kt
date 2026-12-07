package seg3102.carhms.contracts.steps

import seg3102.carhms.application.dtos.queries.HikeSummaryDto
import seg3102.carhms.application.dtos.queries.ReminderResultDto
import seg3102.carhms.application.dtos.queries.SignUpResultDto
import seg3102.carhms.application.usecases.BrowseHikes
import seg3102.carhms.application.usecases.CancelHike
import seg3102.carhms.application.usecases.CancelSignUp
import seg3102.carhms.application.usecases.CloseHike
import seg3102.carhms.application.usecases.CreateHike
import seg3102.carhms.application.usecases.RegisterHiker
import seg3102.carhms.application.usecases.SendHikeReminder
import seg3102.carhms.application.usecases.SignUpForHike
import seg3102.carhms.application.usecases.UpdateHiker
import seg3102.carhms.application.usecases.implementation.BrowseHikesImpl
import seg3102.carhms.application.usecases.implementation.CancelHikeImpl
import seg3102.carhms.application.usecases.implementation.CancelSignUpImpl
import seg3102.carhms.application.usecases.implementation.CloseHikeImpl
import seg3102.carhms.application.usecases.implementation.CreateHikeImpl
import seg3102.carhms.application.usecases.implementation.RegisterHikerImpl
import seg3102.carhms.application.usecases.implementation.SendHikeReminderImpl
import seg3102.carhms.application.usecases.implementation.SignUpForHikeImpl
import seg3102.carhms.application.usecases.implementation.UpdateHikerImpl
import seg3102.carhms.domain.common.DomainException
import seg3102.carhms.domain.hike.entities.Hike
import seg3102.carhms.domain.hike.facade.HikeFacade
import seg3102.carhms.domain.hike.facade.HikeFacadeImpl
import seg3102.carhms.domain.hike.services.HikeEligibilityService
import seg3102.carhms.domain.hike.valueobjects.Capacity
import seg3102.carhms.domain.hike.valueobjects.HikeSchedule
import seg3102.carhms.domain.hike.valueobjects.HikeStatus
import seg3102.carhms.domain.hike.valueobjects.MeetingPoint
import seg3102.carhms.domain.hike.valueobjects.RegistrationStatus
import seg3102.carhms.domain.identity.entities.Account
import seg3102.carhms.domain.identity.facade.IdentityFacade
import seg3102.carhms.domain.identity.facade.IdentityFacadeImpl
import seg3102.carhms.domain.identity.valueobjects.PasswordHash
import seg3102.carhms.domain.identity.valueobjects.Role
import seg3102.carhms.domain.member.entities.LeaderCertification
import seg3102.carhms.domain.member.entities.Member
import seg3102.carhms.domain.member.facade.MemberFacade
import seg3102.carhms.domain.member.facade.MemberFacadeImpl
import seg3102.carhms.domain.member.services.MemberRegistrationPolicy
import seg3102.carhms.domain.member.valueobjects.Address
import seg3102.carhms.domain.member.valueobjects.EmergencyContact
import seg3102.carhms.domain.member.valueobjects.LiabilityWaiver
import seg3102.carhms.domain.member.valueobjects.MembershipStatus
import seg3102.carhms.domain.member.valueobjects.SkillLevel
import seg3102.carhms.domain.notification.facade.NotificationFacade
import seg3102.carhms.domain.notification.facade.NotificationFacadeImpl
import seg3102.carhms.domain.notification.services.NotificationMessageComposer
import seg3102.carhms.domain.trail.entities.Trail
import seg3102.carhms.domain.trail.facade.TrailFacade
import seg3102.carhms.domain.trail.facade.TrailFacadeImpl
import seg3102.carhms.domain.trail.valueobjects.DifficultyLevel
import seg3102.carhms.domain.trail.valueobjects.GeoCoordinates
import seg3102.carhms.domain.trail.valueobjects.OpeningSeason
import seg3102.carhms.domain.trail.valueobjects.SurfaceType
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
import seg3102.carhms.stubs.StubInvitationCodeFactory
import seg3102.carhms.stubs.StubMemberFactory
import seg3102.carhms.stubs.StubNotificationFactory
import seg3102.carhms.stubs.StubPasswordHasher
import seg3102.carhms.stubs.StubRegistrationFactory
import seg3102.carhms.stubs.StubTrailFactory
import seg3102.carhms.stubs.StubWeatherPort
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

class ContractWorld {
    val clock = MutableClock()
    val eventPublisher = StubDomainEventPublisher()
    val emailService = StubEmailService()
    val weatherPort = StubWeatherPort()

    val hikeRepository = InMemoryHikeRepository()
    val trailRepository = InMemoryTrailRepository()
    val memberRepository = InMemoryMemberRepository()
    val accountRepository = InMemoryAccountRepository()
    val invitationRepository = InMemoryInvitationRepository()
    val notificationRepository = InMemoryNotificationRepository()

    val hikeFactory = StubHikeFactory()
    val registrationFactory = StubRegistrationFactory()
    val trailFactory = StubTrailFactory()
    val memberFactory = StubMemberFactory()
    val certificationFactory = StubCertificationFactory()
    val accountFactory = StubAccountFactory()
    val invitationCodeFactory = StubInvitationCodeFactory()
    val notificationFactory = StubNotificationFactory()

    val trailFacade: TrailFacade = TrailFacadeImpl(trailRepository)
    val identityFacade: IdentityFacade = IdentityFacadeImpl(
        invitationRepository = invitationRepository,
        accountRepository = accountRepository,
        accountFactory = accountFactory,
        eventPublisher = eventPublisher,
        clock = clock
    )
    val memberFacade: MemberFacade = MemberFacadeImpl(
        memberRepository = memberRepository,
        memberFactory = memberFactory,
        certificationFactory = certificationFactory,
        identityFacade = identityFacade,
        registrationPolicy = MemberRegistrationPolicy(),
        eventPublisher = eventPublisher,
        clock = clock
    )
    val notificationFacade: NotificationFacade = NotificationFacadeImpl(
        notificationFactory = notificationFactory,
        notificationRepository = notificationRepository,
        messageComposer = NotificationMessageComposer(),
        emailService = emailService,
        weatherPort = weatherPort,
        eventPublisher = eventPublisher,
        clock = clock
    )
    val hikeFacade: HikeFacade = HikeFacadeImpl(
        hikeRepository = hikeRepository,
        hikeFactory = hikeFactory,
        registrationFactory = registrationFactory,
        eligibilityService = HikeEligibilityService(),
        memberFacade = memberFacade,
        trailFacade = trailFacade,
        identityFacade = identityFacade,
        notificationFacade = notificationFacade,
        eventPublisher = eventPublisher,
        clock = clock
    )

    val createHikeUseCase: CreateHike = CreateHikeImpl(hikeFacade)
    val closeHikeUseCase: CloseHike = CloseHikeImpl(hikeFacade)
    val signUpForHikeUseCase: SignUpForHike = SignUpForHikeImpl(hikeFacade)
    val cancelSignUpUseCase: CancelSignUp = CancelSignUpImpl(hikeFacade)
    val browseHikesUseCase: BrowseHikes = BrowseHikesImpl(hikeFacade)
    val registerHikerUseCase: RegisterHiker = RegisterHikerImpl(memberFacade, StubPasswordHasher())
    val updateHikerUseCase: UpdateHiker = UpdateHikerImpl(memberFacade, hikeFacade)
    val cancelHikeUseCase: CancelHike = CancelHikeImpl(hikeFacade)
    val sendHikeReminderUseCase: SendHikeReminder = SendHikeReminderImpl(hikeFacade)

    // État partagé d'un scénario
    val membersByName = linkedMapOf<String, Member>()
    val trailsByName = linkedMapOf<String, Trail>()
    val hikesByTitle = linkedMapOf<String, Hike>()
    var currentHikeId: UUID? = null
    var currentMemberId: UUID? = null
    var currentAdminId: UUID? = null
    var lastCreatedHikeId: UUID? = null
    var lastRegisteredMemberId: UUID? = null
    var lastSignUpResult: SignUpResultDto? = null
    var lastBrowseResults: List<HikeSummaryDto> = emptyList()
    var lastReminderResult: ReminderResultDto? = null
    var lastDomainError: DomainException? = null
    var initialHikeStatus: HikeStatus? = null

    fun createSeedMember(
        displayName: String,
        status: MembershipStatus = MembershipStatus.ACTIVE,
        skillLevel: SkillLevel = SkillLevel.INTERMEDIATE,
        certification: LeaderCertification? = null,
        roles: Set<Role> = setOf(Role.HIKER)
    ): Member {
        val parts = displayName.trim().split(" ", limit = 2)
        val first = parts[0]
        val last = parts.getOrElse(1) { "Cairn" }
        val normalizedEmail = "${first.lowercase().replace(Regex("[^a-z0-9]"), "")}.${UUID.randomUUID().toString().take(6)}@cairn.ca"
        val member = Member(
            id = UUID.randomUUID(),
            firstName = first,
            lastName = last,
            birthDate = LocalDate.of(1992, 6, 15),
            email = normalizedEmail,
            phone = "613-555-0100",
            address = Address("100 Rue du Parc", "Ottawa", "ON", "K1A 0A1"),
            emergencyContact = EmergencyContact("Contact Urgence", "613-555-0199"),
            legalGuardian = null,
            liabilityWaiver = LiabilityWaiver(LocalDateTime.now(clock).minusDays(30)),
            status = status,
            skillLevel = skillLevel,
            leaderCertification = certification
        )
        memberRepository.save(member)
        val account = Account(
            id = UUID.randomUUID(),
            memberId = member.id,
            email = member.email,
            passwordHash = PasswordHash("stub-hash"),
            active = true,
            initialRoles = roles
        )
        accountRepository.save(account)
        membersByName[displayName] = member
        return member
    }

    fun ensureDefaultAdmin(): Member {
        val existing = currentAdminId?.let { memberRepository.findById(it) }
        if (existing != null) return existing
        val admin = createSeedMember(
            displayName = "Ava Kami",
            status = MembershipStatus.ACTIVE,
            skillLevel = SkillLevel.EXPERT,
            roles = setOf(Role.HIKER, Role.ADMIN)
        )
        currentAdminId = admin.id
        return admin
    }

    fun createSeedTrail(
        name: String,
        difficulty: DifficultyLevel = DifficultyLevel.INTERMEDIATE,
        openingSeasons: List<OpeningSeason> = listOf(OpeningSeason.ALL_YEAR),
        hikingAllowed: Boolean = true
    ): Trail {
        val trail = trailFactory.create(
            nccId = "NCC-${UUID.randomUUID().toString().take(6).uppercase()}",
            name = name,
            difficulty = difficulty,
            surface = SurfaceType.NATURAL,
            hikingAllowed = hikingAllowed,
            openingSeasons = openingSeasons,
            coordinates = GeoCoordinates(45.4950, -75.8620),
            parkingInformation = null
        )
        trailRepository.save(trail)
        trailsByName[name] = trail
        return trail
    }

    fun createSeedHike(
        title: String,
        trail: Trail,
        leader: Member,
        startDateTime: LocalDateTime,
        registrationDeadline: LocalDateTime,
        capacity: Int,
        confirmedCount: Int = 0,
        waitlistCount: Int = 0,
        forceStatus: HikeStatus? = null
    ): Hike {
        val regs = mutableListOf<seg3102.carhms.domain.hike.entities.Registration>()
        var order = 1L
        repeat(confirmedCount) { idx ->
            val m = createSeedMember("ParticipantC${idx + 1}_${title.take(4)}")
            regs.add(
                registrationFactory.create(
                    memberId = m.id,
                    registeredAt = LocalDateTime.now(clock).minusHours(confirmedCount.toLong() - idx),
                    registrationOrder = order++,
                    initialStatus = RegistrationStatus.CONFIRMED
                )
            )
        }
        repeat(waitlistCount) { idx ->
            val m = createSeedMember("ParticipantW${idx + 1}_${title.take(4)}")
            regs.add(
                registrationFactory.create(
                    memberId = m.id,
                    registeredAt = LocalDateTime.now(clock).minusMinutes(waitlistCount.toLong() - idx),
                    registrationOrder = order++,
                    initialStatus = RegistrationStatus.WAITLISTED
                )
            )
        }
        val computedStatus = forceStatus ?: if (confirmedCount >= capacity) HikeStatus.FULL else HikeStatus.OPEN
        val hike = Hike(
            id = UUID.randomUUID(),
            trailId = trail.id,
            hikeLeaderId = leader.id,
            title = title,
            description = "Description de $title",
            difficulty = trail.difficulty,
            schedule = HikeSchedule(
                startDateTime = startDateTime,
                registrationDeadline = registrationDeadline,
                duration = Duration.ofMinutes(180)
            ),
            capacity = Capacity(capacity),
            meetingPoint = MeetingPoint(trail.coordinates.latitude, trail.coordinates.longitude),
            status = computedStatus,
            initialRegistrations = regs
        )
        hikeRepository.save(hike)
        hikesByTitle[title] = hike
        currentHikeId = hike.id
        return hike
    }

    fun captureDomainError(block: () -> Unit) {
        lastDomainError = null
        try {
            block()
        } catch (ex: DomainException) {
            lastDomainError = ex
        }
    }
}
