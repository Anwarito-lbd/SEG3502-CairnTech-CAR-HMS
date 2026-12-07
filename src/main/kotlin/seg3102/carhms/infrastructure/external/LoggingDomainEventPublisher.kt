package seg3102.carhms.infrastructure.external

import org.slf4j.LoggerFactory
import org.springframework.context.ApplicationEventPublisher
import org.springframework.stereotype.Component
import seg3102.carhms.application.services.DomainEventPublisher
import seg3102.carhms.domain.common.DomainEvent

/** Publie les événements du domaine dans le bus d'événements Spring et les journalise. */
@Component
class LoggingDomainEventPublisher(private val springEvents: ApplicationEventPublisher) : DomainEventPublisher {
    private val log = LoggerFactory.getLogger(javaClass)

    override fun publish(event: DomainEvent) {
        log.info("Événement du domaine : {}", event.javaClass.simpleName)
        springEvents.publishEvent(event)
    }
}
