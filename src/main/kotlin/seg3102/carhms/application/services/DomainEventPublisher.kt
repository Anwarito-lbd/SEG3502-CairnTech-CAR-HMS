package seg3102.carhms.application.services

import seg3102.carhms.domain.common.DomainEvent

interface DomainEventPublisher {
    fun publish(event: DomainEvent)
}
