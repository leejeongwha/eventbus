package com.nhn.eventbus.infrastructure.messaging

import com.nhn.eventbus.domain.model.EventEnvelope
import com.nhn.eventbus.domain.model.RoutedEvent
import com.nhn.eventbus.infrastructure.messaging.EventPublisher
import org.slf4j.LoggerFactory
import org.springframework.context.ApplicationEventPublisher
import org.springframework.stereotype.Component

@Component
class SpringEventPublisher(
    private val applicationEventPublisher: ApplicationEventPublisher
) : EventPublisher {
    private val logger = LoggerFactory.getLogger(SpringEventPublisher::class.java)

    override fun publishEvent(envelope: EventEnvelope) {
        logger.debug("Publishing event to bus: ${envelope.busName}, eventId: ${envelope.event.id}")
        applicationEventPublisher.publishEvent(envelope)
    }

    override fun publishRoutedEvent(routedEvent: RoutedEvent) {
        logger.debug("Publishing routed event: targetType=${routedEvent.targetType}, eventId=${routedEvent.event.id}")
        applicationEventPublisher.publishEvent(routedEvent)
    }

    override fun publishToDLQ(routedEvent: RoutedEvent, error: String) {
        logger.warn("Publishing to DLQ: eventId=${routedEvent.event.id}, error=$error")
        val dlqEvent = DLQEvent(routedEvent, error)
        applicationEventPublisher.publishEvent(dlqEvent)
    }
}

// DLQ 이벤트
data class DLQEvent(
    val routedEvent: RoutedEvent,
    val error: String
)