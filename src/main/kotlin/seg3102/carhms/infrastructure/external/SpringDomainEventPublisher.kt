package seg3102.carhms.infrastructure.external

import org.slf4j.LoggerFactory
import org.springframework.context.ApplicationEventPublisher
import org.springframework.stereotype.Component
import seg3102.carhms.application.services.DomainEventPublisher
import seg3102.carhms.domain.common.DomainEvent

@Component
class SpringDomainEventPublisher(
    private val applicationEventPublisher: ApplicationEventPublisher
) : DomainEventPublisher {

    private val logger = LoggerFactory.getLogger(SpringDomainEventPublisher::class.java)

    override fun publish(event: DomainEvent) {
        logger.info("[DOMAIN-EVENT] {} (id={}, at={})", event::class.simpleName, event.eventId, event.occurredAt)
        applicationEventPublisher.publishEvent(event)
    }
}
