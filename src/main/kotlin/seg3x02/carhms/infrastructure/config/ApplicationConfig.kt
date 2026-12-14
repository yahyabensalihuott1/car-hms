package seg3x02.carhms.infrastructure.config

import org.slf4j.LoggerFactory
import org.springframework.aop.framework.autoproxy.BeanNameAutoProxyCreator
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.ApplicationEventPublisher
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.stereotype.Component
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.interceptor.NameMatchTransactionAttributeSource
import org.springframework.transaction.interceptor.RollbackRuleAttribute
import org.springframework.transaction.interceptor.RuleBasedTransactionAttribute
import org.springframework.transaction.interceptor.TransactionInterceptor
import seg3x02.carhms.application.services.EmailService
import seg3x02.carhms.application.services.PasswordHasher
import seg3x02.carhms.application.services.TrailCatalogService
import seg3x02.carhms.application.services.WeatherService
import seg3x02.carhms.application.usecases.AuthenticateUser
import seg3x02.carhms.application.usecases.BrowseHikes
import seg3x02.carhms.application.usecases.BrowseTrails
import seg3x02.carhms.application.usecases.CancelHike
import seg3x02.carhms.application.usecases.CancelSignUp
import seg3x02.carhms.application.usecases.ConsultHikers
import seg3x02.carhms.application.usecases.CreateHike
import seg3x02.carhms.application.usecases.GenerateTrailUsageReport
import seg3x02.carhms.application.usecases.ManageInvitationCodes
import seg3x02.carhms.application.usecases.RegisterHiker
import seg3x02.carhms.application.usecases.RunScheduledTasks
import seg3x02.carhms.application.usecases.SignUpForHike
import seg3x02.carhms.application.usecases.SynchronizeTrails
import seg3x02.carhms.application.usecases.UpdateHiker
import seg3x02.carhms.application.usecases.CloseHike
import seg3x02.carhms.application.usecases.SendHikeReminder
import seg3x02.carhms.application.usecases.implementation.AuthenticateUserImpl
import seg3x02.carhms.application.usecases.implementation.BrowseHikesImpl
import seg3x02.carhms.application.usecases.implementation.BrowseTrailsImpl
import seg3x02.carhms.application.usecases.implementation.CancelHikeImpl
import seg3x02.carhms.application.usecases.implementation.CancelSignUpImpl
import seg3x02.carhms.application.usecases.implementation.CloseHikeImpl
import seg3x02.carhms.application.usecases.implementation.ConsultHikersImpl
import seg3x02.carhms.application.usecases.implementation.CreateHikeImpl
import seg3x02.carhms.application.usecases.implementation.GenerateTrailUsageReportImpl
import seg3x02.carhms.application.usecases.implementation.ManageInvitationCodesImpl
import seg3x02.carhms.application.usecases.implementation.RegisterHikerImpl
import seg3x02.carhms.application.usecases.implementation.RunScheduledTasksImpl
import seg3x02.carhms.application.usecases.implementation.SendHikeReminderImpl
import seg3x02.carhms.application.usecases.implementation.SignUpForHikeImpl
import seg3x02.carhms.application.usecases.implementation.SynchronizeTrailsImpl
import seg3x02.carhms.application.usecases.implementation.UpdateHikerImpl
import seg3x02.carhms.domain.common.events.DomainEvent
import seg3x02.carhms.domain.common.events.DomainEventEmitter
import seg3x02.carhms.domain.hike.facade.HikeFacade
import seg3x02.carhms.domain.hike.facade.implementation.HikeFacadeImpl
import seg3x02.carhms.domain.hike.factories.HikeFactory
import seg3x02.carhms.domain.hike.repositories.HikeRepository
import seg3x02.carhms.domain.hiker.facade.HikerFacade
import seg3x02.carhms.domain.hiker.facade.implementation.HikerFacadeImpl
import seg3x02.carhms.domain.hiker.factories.HikerFactory
import seg3x02.carhms.domain.hiker.repositories.HikerRepository
import seg3x02.carhms.domain.hiker.repositories.InvitationCodeRepository
import seg3x02.carhms.domain.identity.facade.IdentityFacade
import seg3x02.carhms.domain.identity.facade.implementation.IdentityFacadeImpl
import seg3x02.carhms.domain.identity.factories.UserAccountFactory
import seg3x02.carhms.domain.identity.repositories.UserAccountRepository
import seg3x02.carhms.domain.notification.facade.NotificationFacade
import seg3x02.carhms.domain.notification.facade.implementation.NotificationFacadeImpl
import seg3x02.carhms.domain.notification.factories.NotificationFactory
import seg3x02.carhms.domain.notification.repositories.NotificationRepository
import seg3x02.carhms.domain.registration.facade.RegistrationFacade
import seg3x02.carhms.domain.registration.facade.implementation.RegistrationFacadeImpl
import seg3x02.carhms.domain.registration.factories.RegistrationFactory
import seg3x02.carhms.domain.registration.repositories.RegistrationRepository
import seg3x02.carhms.domain.trail.facade.TrailFacade
import seg3x02.carhms.domain.trail.facade.implementation.TrailFacadeImpl
import seg3x02.carhms.domain.trail.factories.TrailFactory
import seg3x02.carhms.domain.trail.repositories.TrailRepository
import java.time.Clock
import java.time.ZoneId

/**
 * Racine de composition : les couches domaine et application ne connaissent pas Spring.
 * Leurs implémentations sont instanciées ici, et leurs dépendances (fabriques, dépôts,
 * services externes) sont injectées sous forme d'interfaces (inversion des dépendances).
 */
@Configuration
class ApplicationConfig {

    @Bean
    fun clock(@Value("\${carhms.time-zone:America/Toronto}") zone: String): Clock = Clock.system(ZoneId.of(zone))

    // ---------------- Façades du domaine ----------------

    @Bean
    fun hikerFacade(f: HikerFactory, r: HikerRepository, c: InvitationCodeRepository, e: DomainEventEmitter): HikerFacade =
        HikerFacadeImpl(f, r, c, e)

    @Bean
    fun trailFacade(f: TrailFactory, r: TrailRepository, e: DomainEventEmitter): TrailFacade = TrailFacadeImpl(f, r, e)

    @Bean
    fun hikeFacade(f: HikeFactory, r: HikeRepository, e: DomainEventEmitter): HikeFacade = HikeFacadeImpl(f, r, e)

    @Bean
    fun registrationFacade(f: RegistrationFactory, r: RegistrationRepository, e: DomainEventEmitter): RegistrationFacade =
        RegistrationFacadeImpl(f, r, e)

    @Bean
    fun notificationFacade(f: NotificationFactory, r: NotificationRepository, e: DomainEventEmitter): NotificationFacade =
        NotificationFacadeImpl(f, r, e)

    @Bean
    fun identityFacade(f: UserAccountFactory, r: UserAccountRepository, e: DomainEventEmitter): IdentityFacade =
        IdentityFacadeImpl(f, r, e)

    // ---------------- Cas d'utilisation (noms *UseCase : transactionnels) ----------------

    @Bean
    fun browseHikesUseCase(k: HikeFacade, h: HikerFacade, r: RegistrationFacade, t: TrailFacade, i: IdentityFacade, clock: Clock): BrowseHikes =
        BrowseHikesImpl(k, h, r, t, i, clock)

    @Bean
    fun browseTrailsUseCase(t: TrailFacade): BrowseTrails = BrowseTrailsImpl(t)

    @Bean
    fun registerHikerUseCase(h: HikerFacade, i: IdentityFacade, p: PasswordHasher, clock: Clock): RegisterHiker = RegisterHikerImpl(h, i, p, clock)

    @Bean
    fun signUpForHikeUseCase(
        h: HikerFacade, k: HikeFacade, r: RegistrationFacade, n: NotificationFacade, e: EmailService, clock: Clock
    ): SignUpForHike = SignUpForHikeImpl(h, k, r, n, e, clock)

    @Bean
    fun cancelSignUpUseCase(
        h: HikerFacade, k: HikeFacade, r: RegistrationFacade, n: NotificationFacade, e: EmailService, clock: Clock
    ): CancelSignUp = CancelSignUpImpl(h, k, r, n, e, clock)

    @Bean
    fun updateHikerUseCase(h: HikerFacade, i: IdentityFacade, p: PasswordHasher, clock: Clock): UpdateHiker = UpdateHikerImpl(h, i, p, clock)

    @Bean
    fun closeHikeUseCase(k: HikeFacade, clock: Clock): CloseHike = CloseHikeImpl(k, clock)

    @Bean
    fun sendHikeReminderUseCase(
        h: HikerFacade, k: HikeFacade, r: RegistrationFacade, n: NotificationFacade, w: WeatherService, e: EmailService, clock: Clock
    ): SendHikeReminder = SendHikeReminderImpl(h, k, r, n, w, e, clock)

    @Bean
    fun createHikeUseCase(h: HikerFacade, t: TrailFacade, k: HikeFacade, clock: Clock): CreateHike = CreateHikeImpl(h, t, k, clock)

    @Bean
    fun cancelHikeUseCase(
        h: HikerFacade, k: HikeFacade, r: RegistrationFacade, i: IdentityFacade, n: NotificationFacade, e: EmailService, clock: Clock
    ): CancelHike = CancelHikeImpl(h, k, r, i, n, e, clock)

    @Bean
    fun authenticateUserUseCase(i: IdentityFacade, h: HikerFacade): AuthenticateUser = AuthenticateUserImpl(i, h)

    @Bean
    fun consultHikersUseCase(h: HikerFacade, i: IdentityFacade, k: HikeFacade, r: RegistrationFacade, clock: Clock): ConsultHikers =
        ConsultHikersImpl(h, i, k, r, clock)

    @Bean
    fun generateTrailUsageReportUseCase(i: IdentityFacade, k: HikeFacade, r: RegistrationFacade, t: TrailFacade): GenerateTrailUsageReport =
        GenerateTrailUsageReportImpl(i, k, r, t)

    @Bean
    fun manageInvitationCodesUseCase(i: IdentityFacade, h: HikerFacade, clock: Clock): ManageInvitationCodes = ManageInvitationCodesImpl(i, h, clock)

    @Bean
    fun runScheduledTasksUseCase(
        k: HikeFacade, n: NotificationFacade, close: CloseHike, remind: SendHikeReminder, e: EmailService, clock: Clock
    ): RunScheduledTasks = RunScheduledTasksImpl(k, n, close, remind, e, clock)

    @Bean
    fun synchronizeTrailsUseCase(t: TrailFacade, s: TrailCatalogService, clock: Clock): SynchronizeTrails = SynchronizeTrailsImpl(t, s, clock)

    // ---------------- Une transaction par exécution d'un cas d'utilisation ----------------

    @Bean
    fun useCaseTransactionInterceptor(tm: PlatformTransactionManager): TransactionInterceptor {
        val attribute = RuleBasedTransactionAttribute().apply {
            rollbackRules = listOf(RollbackRuleAttribute(RuntimeException::class.java))
        }
        val source = NameMatchTransactionAttributeSource().apply { addTransactionalMethod("*", attribute) }
        return TransactionInterceptor(tm, source)
    }

    @Bean
    fun useCaseTransactionProxyCreator(): BeanNameAutoProxyCreator = BeanNameAutoProxyCreator().apply {
        setBeanNames("*UseCase")
        setInterceptorNames("useCaseTransactionInterceptor")
        isProxyTargetClass = false // proxys sur les interfaces des cas d'utilisation
    }
}

/** Émetteur d'événements de domaine : journalise et publie dans le contexte Spring. */
@Component
class SpringDomainEventEmitter(private val publisher: ApplicationEventPublisher) : DomainEventEmitter {
    private val log = LoggerFactory.getLogger("seg3x02.carhms.events")

    override fun emit(event: DomainEvent) {
        log.info("Événement de domaine : {}", event)
        publisher.publishEvent(event)
    }
}
