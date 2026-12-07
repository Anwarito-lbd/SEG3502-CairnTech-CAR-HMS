package seg3102.carhms.infrastructure.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.scheduling.annotation.EnableScheduling
import org.springframework.transaction.PlatformTransactionManager
import seg3102.carhms.application.services.DomainEventPublisher
import seg3102.carhms.application.services.EmailService
import seg3102.carhms.application.services.PasswordHasher
import seg3102.carhms.application.services.TrailRouteCatalog
import seg3102.carhms.application.services.WeatherPort
import seg3102.carhms.application.usecases.AccountView
import seg3102.carhms.application.usecases.BrowseHikes
import seg3102.carhms.application.usecases.CancelHike
import seg3102.carhms.application.usecases.CancelSignUp
import seg3102.carhms.application.usecases.CloseHike
import seg3102.carhms.application.usecases.ConsultHikes
import seg3102.carhms.application.usecases.CreateHike
import seg3102.carhms.application.usecases.GenerateTrailUsageReport
import seg3102.carhms.application.usecases.ListHikers
import seg3102.carhms.application.usecases.ListTrails
import seg3102.carhms.application.usecases.RegisterHiker
import seg3102.carhms.application.usecases.ScheduledHikeMaintenance
import seg3102.carhms.application.usecases.SendHikeReminder
import seg3102.carhms.application.usecases.SignIn
import seg3102.carhms.application.usecases.SignUpForHike
import seg3102.carhms.application.usecases.UpdateHiker
import seg3102.carhms.application.usecases.implementation.AccountViewImpl
import seg3102.carhms.application.usecases.implementation.BrowseHikesImpl
import seg3102.carhms.application.usecases.implementation.CancelHikeImpl
import seg3102.carhms.application.usecases.implementation.CancelSignUpImpl
import seg3102.carhms.application.usecases.implementation.CloseHikeImpl
import seg3102.carhms.application.usecases.implementation.ConsultHikesImpl
import seg3102.carhms.application.usecases.implementation.CreateHikeImpl
import seg3102.carhms.application.usecases.implementation.GenerateTrailUsageReportImpl
import seg3102.carhms.application.usecases.implementation.ListHikersImpl
import seg3102.carhms.application.usecases.implementation.ListTrailsImpl
import seg3102.carhms.application.usecases.implementation.RegisterHikerImpl
import seg3102.carhms.application.usecases.implementation.ScheduledHikeMaintenanceImpl
import seg3102.carhms.application.usecases.implementation.SendHikeReminderImpl
import seg3102.carhms.application.usecases.implementation.SignInImpl
import seg3102.carhms.application.usecases.implementation.SignUpForHikeImpl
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
import seg3102.carhms.domain.trail.facade.TrailFacade
import seg3102.carhms.domain.trail.facade.TrailFacadeImpl
import seg3102.carhms.domain.trail.repositories.TrailRepository
import java.time.Clock
import java.time.ZoneId

/**
 * Racine de composition : les couches domaine et application ne connaissent pas Spring.
 * Les dépendances (dépôts, fabriques, services externes) sont injectées ici par constructeur.
 */
@Configuration
@EnableScheduling
class CarHmsConfiguration(private val tx: PlatformTransactionManager) {

    @Bean
    fun clock(): Clock = Clock.system(ZoneId.of("America/Toronto"))

    // ---- Façades du domaine ----

    @Bean
    fun trailFacade(trailRepository: TrailRepository): TrailFacade = TrailFacadeImpl(trailRepository)

    @Bean
    fun identityFacade(
        invitationRepository: InvitationRepository,
        accountRepository: AccountRepository,
        accountFactory: AccountFactory,
        eventPublisher: DomainEventPublisher,
        clock: Clock
    ): IdentityFacade = IdentityFacadeImpl(invitationRepository, accountRepository, accountFactory, eventPublisher, clock)

    @Bean
    fun memberFacade(
        memberRepository: MemberRepository,
        memberFactory: MemberFactory,
        certificationFactory: CertificationFactory,
        identityFacade: IdentityFacade,
        eventPublisher: DomainEventPublisher,
        clock: Clock
    ): MemberFacade = MemberFacadeImpl(
        memberRepository, memberFactory, certificationFactory, identityFacade,
        MemberRegistrationPolicy(), eventPublisher, clock
    )

    @Bean
    fun notificationFacade(
        notificationFactory: NotificationFactory,
        notificationRepository: NotificationRepository,
        emailService: EmailService,
        weatherPort: WeatherPort,
        eventPublisher: DomainEventPublisher,
        clock: Clock
    ): NotificationFacade = NotificationFacadeImpl(
        notificationFactory, notificationRepository, NotificationMessageComposer(),
        emailService, weatherPort, eventPublisher, clock
    )

    @Bean
    fun hikeFacade(
        hikeRepository: HikeRepository,
        hikeFactory: HikeFactory,
        registrationFactory: RegistrationFactory,
        memberFacade: MemberFacade,
        trailFacade: TrailFacade,
        identityFacade: IdentityFacade,
        notificationFacade: NotificationFacade,
        eventPublisher: DomainEventPublisher,
        clock: Clock
    ): HikeFacade = HikeFacadeImpl(
        hikeRepository, hikeFactory, registrationFactory, HikeEligibilityService(),
        memberFacade, trailFacade, identityFacade, notificationFacade, eventPublisher, clock
    )

    // ---- Commandes de la couche application (une transaction par appel) ----

    private inline fun <reified T : Any> transactional(target: T): T =
        UseCaseTransactions.proxy(T::class.java, target, tx)

    @Bean
    fun createHike(hikeFacade: HikeFacade): CreateHike = transactional<CreateHike>(CreateHikeImpl(hikeFacade))

    @Bean
    fun closeHike(hikeFacade: HikeFacade): CloseHike = transactional<CloseHike>(CloseHikeImpl(hikeFacade))

    @Bean
    fun signUpForHike(hikeFacade: HikeFacade): SignUpForHike = transactional<SignUpForHike>(SignUpForHikeImpl(hikeFacade))

    @Bean
    fun cancelSignUp(hikeFacade: HikeFacade): CancelSignUp = transactional<CancelSignUp>(CancelSignUpImpl(hikeFacade))

    @Bean
    fun cancelHike(hikeFacade: HikeFacade): CancelHike = transactional<CancelHike>(CancelHikeImpl(hikeFacade))

    @Bean
    fun sendHikeReminder(hikeFacade: HikeFacade): SendHikeReminder =
        transactional<SendHikeReminder>(SendHikeReminderImpl(hikeFacade))

    @Bean
    fun browseHikes(hikeFacade: HikeFacade): BrowseHikes = transactional<BrowseHikes>(BrowseHikesImpl(hikeFacade))

    @Bean
    fun registerHiker(memberFacade: MemberFacade, passwordHasher: PasswordHasher): RegisterHiker =
        transactional<RegisterHiker>(RegisterHikerImpl(memberFacade, passwordHasher))

    @Bean
    fun updateHiker(memberFacade: MemberFacade, hikeFacade: HikeFacade): UpdateHiker =
        transactional<UpdateHiker>(UpdateHikerImpl(memberFacade, hikeFacade))

    @Bean
    fun signIn(identityFacade: IdentityFacade, passwordHasher: PasswordHasher): SignIn =
        transactional<SignIn>(SignInImpl(identityFacade, passwordHasher))

    @Bean
    fun accountView(identityFacade: IdentityFacade, memberFacade: MemberFacade): AccountView =
        transactional<AccountView>(AccountViewImpl(identityFacade, memberFacade))

    @Bean
    fun listHikers(identityFacade: IdentityFacade, memberFacade: MemberFacade): ListHikers =
        transactional<ListHikers>(ListHikersImpl(identityFacade, memberFacade))

    @Bean
    fun consultHikes(
        hikeFacade: HikeFacade,
        memberFacade: MemberFacade,
        trailFacade: TrailFacade,
        identityFacade: IdentityFacade,
        trailRouteCatalog: TrailRouteCatalog,
        clock: Clock
    ): ConsultHikes = transactional<ConsultHikes>(
        ConsultHikesImpl(hikeFacade, memberFacade, trailFacade, identityFacade, trailRouteCatalog, clock)
    )

    @Bean
    fun listTrails(trailFacade: TrailFacade, trailRouteCatalog: TrailRouteCatalog): ListTrails =
        transactional<ListTrails>(ListTrailsImpl(trailFacade, trailRouteCatalog))

    @Bean
    fun generateTrailUsageReport(
        identityFacade: IdentityFacade,
        trailFacade: TrailFacade,
        hikeFacade: HikeFacade,
        clock: Clock
    ): GenerateTrailUsageReport = transactional<GenerateTrailUsageReport>(
        GenerateTrailUsageReportImpl(identityFacade, trailFacade, hikeFacade, clock)
    )

    /**
     * Pas de transaction englobante : chaque fermeture / rappel délégué ouvre sa propre transaction,
     * pour qu'un échec sur une randonnée n'annule pas le traitement des autres.
     */
    @Bean
    fun scheduledHikeMaintenance(
        hikeFacade: HikeFacade,
        closeHike: CloseHike,
        sendHikeReminder: SendHikeReminder,
        clock: Clock
    ): ScheduledHikeMaintenance = ScheduledHikeMaintenanceImpl(hikeFacade, closeHike, sendHikeReminder, clock)
}
