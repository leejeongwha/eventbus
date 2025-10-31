package com.nhn.eventbus.application.delivery

import com.nhn.eventbus.domain.model.RoutedEvent
import com.nhn.eventbus.domain.model.TargetType
import com.nhn.eventbus.infrastructure.messaging.EventPublisher
import org.slf4j.LoggerFactory
import org.springframework.context.event.EventListener
import org.springframework.retry.annotation.Backoff
import org.springframework.retry.annotation.Retryable
import org.springframework.scheduling.annotation.Async
import org.springframework.stereotype.Service

private val logger = LoggerFactory.getLogger(TargetDeliveryService::class.java)

@Service
class TargetDeliveryService(
    private val handlers: List<TargetDeliveryHandler>,
    private val eventPublisher: EventPublisher
) {
    private val handlerMap: Map<TargetType, TargetDeliveryHandler> = 
        handlers.associateBy { it.supportedType() }
    
    @Async
    @EventListener
    @Retryable(
        maxAttempts = 3,
        backoff = Backoff(delay = 1000, multiplier = 2.0)
    )
    fun deliverEvent(routedEvent: RoutedEvent) {
        logger.info("Delivering event: targetType=${routedEvent.targetType}, eventId=${routedEvent.event.id}")
        
        val handler = handlerMap[routedEvent.targetType]
        
        if (handler == null) {
            logger.error("No handler found for target type: ${routedEvent.targetType}")
            return
        }
        
        try {
            val result = handler.deliver(routedEvent)
            
            if (result.success) {
                logger.info("Event delivered successfully: eventId=${routedEvent.event.id}")
            } else {
                logger.error("Event delivery failed: eventId=${routedEvent.event.id}, error=${result.error}")
                handleDeliveryFailure(routedEvent, result.error ?: "Unknown error")
            }
        } catch (e: Exception) {
            logger.error("Exception during event delivery: eventId=${routedEvent.event.id}", e)
            handleDeliveryFailure(routedEvent, e.message ?: "Unknown exception")
        }
    }
    
    private fun handleDeliveryFailure(routedEvent: RoutedEvent, error: String) {
        // Send to DLQ after max retries
        if (routedEvent.attemptCount >= 3) {
            eventPublisher.publishToDLQ(routedEvent, error)
        }
    }
}

// Handler interface
interface TargetDeliveryHandler {
    fun supportedType(): TargetType
    fun deliver(routedEvent: RoutedEvent): DeliveryResult
}

data class DeliveryResult(
    val success: Boolean,
    val error: String? = null,
    val responseData: Any? = null
) {
    companion object {
        fun success(responseData: Any? = null) = DeliveryResult(true, null, responseData)
        fun failure(error: String) = DeliveryResult(false, error)
    }
}