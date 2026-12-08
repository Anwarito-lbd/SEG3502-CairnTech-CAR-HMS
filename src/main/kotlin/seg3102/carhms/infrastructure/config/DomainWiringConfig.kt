package seg3102.carhms.infrastructure.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import seg3102.carhms.application.services.DomainEventPublisher
import seg3102.carhms.application.services.EmailService
import seg3102.carhms.application.services.NccTrailPort
import seg3102.carhms.application.services.PasswordHasher
import seg3102.carhms.application.services.TokenService
import seg3102.carhms.application.services.WeatherPort
import seg3102.carhms.application.usecases.BrowseHikes
import seg3102.carhms.application.usecases.CancelHike
import seg3102.carhms.application.usecases.CancelSignUp
import seg3102.carhms.application.usecases.CloseHike
import seg3102.carhms.application.usecases.CreateHike
import seg3102.carhms.application.usecases.GenerateTrailUsageReport
import seg3102.carhms.application.usecases.GetHikeDetails
import seg3102.carhms.application.usecases.GetMemberProfile
import seg3102.carhms.application.usecases.GetMyHikes
import seg3102.carhms.application.usecases.GetTrails
import seg3102.carhms.application.usecases.ManageInvitations
import seg3102.carhms.application.usecases.RegisterHiker
import seg3102.carhms.application.usecases.RunScheduledJobs
import seg3102.carhms.application.usecases.SendHikeReminder
import seg3102.carhms.application.usecases.SignIn
import seg3102.carhms.application.usecases.SignOut
import seg3102.carhms.application.usecases.SignUpForHike
import seg3102.carhms.application.usecases.SyncNccTrails
import seg3102.carhms.application.usecases.UpdateHiker
import seg3102.carhms.application.usecases.implementation.BrowseHikesImpl
import seg3102.carhms.application.usecases.implementation.CancelHikeImpl
import seg3102.carhms.application.usecases.implementation.CancelSignUpImpl
import seg3102.carhms.application.usecases.implementation.CloseHikeImpl
import seg3102.carhms.application.usecases.implementation.CreateHikeImpl
import seg3102.carhms.application.usecases.implementation.GenerateTrailUsageReportImpl
import seg3102.carhms.application.usecases.implementation.GetHikeDetailsImpl
import seg3102.carhms.application.usecases.implementation.GetMemberProfileImpl
import seg3102.carhms.application.usecases.implementation.GetMyHikesImpl
import seg3102.carhms.application.usecases.implementation.GetTrailsImpl
import seg3102.carhms.application.usecases.implementation.ManageInvitationsImpl
import seg3102.carhms.application.usecases.implementation.RegisterHikerImpl
import seg3102.carhms.application.usecases.implementation.RunScheduledJobsImpl
import seg3102.carhms.application.usecases.implementation.SendHikeReminderImpl
import seg3102.carhms.application.usecases.implementation.SignInImpl
import seg3102.carhms.application.usecases.implementation.SignOutImpl
import seg3102.carhms.application.usecases.implementation.SignUpForHikeImpl
import seg3102.carhms.application.usecases.implementation.SyncNccTrailsImpl
import seg3102.carhms.application.usecases.implementation.UpdateHikerImpl
import seg3102.carhms.domain.hike.facade.HikeFacade
import seg3102.carhms.domain.hike.facade.HikeFacadeImpl
import seg3102.carhms.domain.hike.factories.HikeFactory
import seg3102.carhms.domain.hike.factories.RegistrationFactory
import seg3102.carhms.domain.hike.repositories.HikeRepository
import seg3102.carhms.domain.hike.services.HikeEligibilityService
import seg3102.carhms.domain.identity.facade.IdentityFacade
import seg3102.carhms.domain.identity.facade.IdentityFacadeImpl
import seg3102.carhms.domain.identity.factories.AccountFactory
import seg3102.carhms.domain.identity.factories.InvitationCodeFactory
import seg3102.carhms.domain.identity.repositories.AccountRepository
import seg3102.carhms.domain.identity.repositories.InvitationRepository
import seg3102.carhms.domain.member.facade.MemberFacade
import seg3102.carhms.domain.member.facade.MemberFacadeImpl
import seg3102.carhms.domain.member.factories.CertificationFactory
import seg3102.carhms.domain.member.factories.MemberFactory
import seg3102.carhms.domain.member.repositories.MemberRepository
import seg3102.carhms.domain.member.services.MemberRegistrationPolicy
import seg3102.carhms.domain.notification.facade.NotificationFacade
import seg3102.carhms.domain.notification.facade.NotificationFacadeImpl
import seg3102.carhms.domain.notification.factories.NotificationFactory
import seg3102.carhms.domain.notification.repositories.NotificationRepository
import seg3102.carhms.domain.notification.services.NotificationMessageComposer
import seg3102.carhms.domain.reporting.facade.ReportingFacade
import seg3102.carhms.domain.reporting.facade.ReportingFacadeImpl
import seg3102.carhms.domain.reporting.services.TrailUsageCalculator
import seg3102.carhms.domain.trail.facade.TrailFacade
import seg3102.carhms.domain.trail.facade.TrailFacadeImpl
import seg3102.carhms.domain.trail.factories.TrailFactory
import seg3102.carhms.domain.trail.repositories.TrailRepository
import java.time.Clock
import java.time.ZoneId

/**
 * Configuration d'injection de dépendances (inversion de dépendances / Clean Architecture).
 * Les couches `domain` et `application` restent totalement indépendantes de Spring.
 */
@Configuration
class DomainWiringConfig {

    @Bean
    fun appClock(): Clock = Clock.system(ZoneId.of("America/Toronto"))

    // Services de domaine sans état
    @Bean fun hikeEligibilityService(): HikeEligibilityService = HikeEligibilityService()
    @Bean fun memberRegistrationPolicy(): MemberRegistrationPolicy = MemberRegistrationPolicy()
    @Bean fun notificationMessageComposer(): NotificationMessageComposer = NotificationMessageComposer()
    @Bean fun trailUsageCalculator(): TrailUsageCalculator = TrailUsageCalculator()

    // Façades de sous-domaines
    @Bean
    fun trailFacade(trailRepository: TrailRepository): TrailFacade =
        TrailFacadeImpl(trailRepository)

    @Bean
    fun identityFacade(
        invitationRepository: InvitationRepository,
        accountRepository: AccountRepository,
        accountFactory: AccountFactory,
        eventPublisher: DomainEventPublisher,
        clock: Clock,
        invitationCodeFactory: InvitationCodeFactory
    ): IdentityFacade = IdentityFacadeImpl(
        invitationRepository = invitationRepository,
        accountRepository = accountRepository,
        accountFactory = accountFactory,
        eventPublisher = eventPublisher,
        clock = clock,
        invitationCodeFactory = invitationCodeFactory
    )

    @Bean
    fun memberFacade(
        memberRepository: MemberRepository,
        memberFactory: MemberFactory,
        certificationFactory: CertificationFactory,
        identityFacade: IdentityFacade,
        registrationPolicy: MemberRegistrationPolicy,
        eventPublisher: DomainEventPublisher,
        clock: Clock
    ): MemberFacade = MemberFacadeImpl(
        memberRepository = memberRepository,
        memberFactory = memberFactory,
        certificationFactory = certificationFactory,
        identityFacade = identityFacade,
        registrationPolicy = registrationPolicy,
        eventPublisher = eventPublisher,
        clock = clock
    )

    @Bean
    fun notificationFacade(
        notificationFactory: NotificationFactory,
        notificationRepository: NotificationRepository,
        messageComposer: NotificationMessageComposer,
        emailService: EmailService,
        weatherPort: WeatherPort,
        eventPublisher: DomainEventPublisher,
        clock: Clock
    ): NotificationFacade = NotificationFacadeImpl(
        notificationFactory = notificationFactory,
        notificationRepository = notificationRepository,
        messageComposer = messageComposer,
        emailService = emailService,
        weatherPort = weatherPort,
        eventPublisher = eventPublisher,
        clock = clock
    )

    @Bean
    fun hikeFacade(
        hikeRepository: HikeRepository,
        hikeFactory: HikeFactory,
        registrationFactory: RegistrationFactory,
        eligibilityService: HikeEligibilityService,
        memberFacade: MemberFacade,
        trailFacade: TrailFacade,
        identityFacade: IdentityFacade,
        notificationFacade: NotificationFacade,
        eventPublisher: DomainEventPublisher,
        clock: Clock
    ): HikeFacade = HikeFacadeImpl(
        hikeRepository = hikeRepository,
        hikeFactory = hikeFactory,
        registrationFactory = registrationFactory,
        eligibilityService = eligibilityService,
        memberFacade = memberFacade,
        trailFacade = trailFacade,
        identityFacade = identityFacade,
        notificationFacade = notificationFacade,
        eventPublisher = eventPublisher,
        clock = clock
    )

    @Bean
    fun reportingFacade(
        trailFacade: TrailFacade,
        hikeFacade: HikeFacade,
        identityFacade: IdentityFacade,
        calculator: TrailUsageCalculator,
        clock: Clock
    ): ReportingFacade = ReportingFacadeImpl(
        trailFacade = trailFacade,
        hikeFacade = hikeFacade,
        identityFacade = identityFacade,
        calculator = calculator,
        clock = clock
    )

    // Cas d'utilisation de la couche application (UC01 à UC12 + requêtes applicatives)
    @Bean fun createHikeUseCase(hikeFacade: HikeFacade): CreateHike = CreateHikeImpl(hikeFacade)
    @Bean fun closeHikeUseCase(hikeFacade: HikeFacade): CloseHike = CloseHikeImpl(hikeFacade)
    @Bean fun signUpForHikeUseCase(hikeFacade: HikeFacade): SignUpForHike = SignUpForHikeImpl(hikeFacade)
    @Bean fun cancelSignUpUseCase(hikeFacade: HikeFacade): CancelSignUp = CancelSignUpImpl(hikeFacade)
    @Bean fun browseHikesUseCase(hikeFacade: HikeFacade): BrowseHikes = BrowseHikesImpl(hikeFacade)
    @Bean fun registerHikerUseCase(memberFacade: MemberFacade, passwordHasher: PasswordHasher): RegisterHiker =
        RegisterHikerImpl(memberFacade, passwordHasher)
    @Bean fun updateHikerUseCase(memberFacade: MemberFacade, hikeFacade: HikeFacade): UpdateHiker =
        UpdateHikerImpl(memberFacade, hikeFacade)
    @Bean fun cancelHikeUseCase(hikeFacade: HikeFacade): CancelHike = CancelHikeImpl(hikeFacade)
    @Bean fun sendHikeReminderUseCase(hikeFacade: HikeFacade): SendHikeReminder = SendHikeReminderImpl(hikeFacade)

    @Bean
    fun signInUseCase(
        identityFacade: IdentityFacade,
        memberFacade: MemberFacade,
        passwordHasher: PasswordHasher,
        tokenService: TokenService,
        clock: Clock
    ): SignIn = SignInImpl(identityFacade, memberFacade, passwordHasher, tokenService, clock)

    @Bean
    fun signOutUseCase(tokenService: TokenService): SignOut = SignOutImpl(tokenService)

    @Bean
    fun generateTrailUsageReportUseCase(reportingFacade: ReportingFacade): GenerateTrailUsageReport =
        GenerateTrailUsageReportImpl(reportingFacade)

    @Bean fun getTrailsUseCase(trailFacade: TrailFacade): GetTrails = GetTrailsImpl(trailFacade)
    @Bean fun getHikeDetailsUseCase(
        hikeFacade: HikeFacade,
        trailFacade: TrailFacade,
        memberFacade: MemberFacade,
        clock: Clock
    ): GetHikeDetails = GetHikeDetailsImpl(hikeFacade, trailFacade, memberFacade, clock)

    @Bean fun getMyHikesUseCase(
        hikeFacade: HikeFacade,
        trailFacade: TrailFacade,
        memberFacade: MemberFacade
    ): GetMyHikes = GetMyHikesImpl(hikeFacade, trailFacade, memberFacade)

    @Bean fun getMemberProfileUseCase(
        memberFacade: MemberFacade,
        identityFacade: IdentityFacade
    ): GetMemberProfile = GetMemberProfileImpl(memberFacade, identityFacade)

    @Bean fun manageInvitationsUseCase(identityFacade: IdentityFacade): ManageInvitations =
        ManageInvitationsImpl(identityFacade)

    @Bean fun runScheduledJobsUseCase(hikeFacade: HikeFacade): RunScheduledJobs =
        RunScheduledJobsImpl(hikeFacade)

    @Bean fun syncNccTrailsUseCase(
        nccTrailPort: NccTrailPort,
        trailFacade: TrailFacade,
        trailFactory: TrailFactory
    ): SyncNccTrails = SyncNccTrailsImpl(nccTrailPort, trailFacade, trailFactory)
}
