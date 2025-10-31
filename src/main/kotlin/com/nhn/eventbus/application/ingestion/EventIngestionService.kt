package com.nhn.eventbus.application.ingestion

import com.nhn.eventbus.domain.model.CloudEvent
import com.nhn.eventbus.domain.model.EventBus
import com.nhn.eventbus.domain.model.EventEnvelope
import com.nhn.eventbus.domain.repository.EventBusRepository
import com.nhn.eventbus.infrastructure.messaging.EventPublisher
import com.nhn.eventbus.infrastructure.ratelimit.RateLimiter
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.*
import java.util.concurrent.ConcurrentHashMap

@Service
class EventIngestionService(
    private val eventBusRepository: EventBusRepository,
    private val eventPublisher: EventPublisher,
    private val eventValidator: EventValidator,
    private val rateLimiter: RateLimiter
) {
    private val logger = LoggerFactory.getLogger(EventIngestionService::class.java)

    // 메모리 기반 Idempotency 저장소 (24시간 TTL)
    private val idempotencyStore = ConcurrentHashMap<String, IdempotencyRecord>()
    
    @Transactional
    fun publish(
        busName: String,
        event: CloudEvent,
        idempotencyKey: String? = null,
        accountId: String = "default"
    ): PublishResult {
        // Rate limiting
        if (!rateLimiter.tryAcquire("bus:$busName")) {
            logger.warn("Rate limit exceeded for bus: $busName")
            return PublishResult.rateLimitExceeded()
        }

        // Get EventBus
        val bus = eventBusRepository.findByNameAndAccountId(busName, accountId)
            .orElseThrow { EventBusNotFoundException("EventBus not found: $busName") }

        // Idempotency check
        if (idempotencyKey != null && isDuplicate(idempotencyKey)) {
            logger.warn("Duplicate event detected: $idempotencyKey")
            return PublishResult.duplicate(event.id)
        }

        // Validation
        val validationResult = eventValidator.validate(event)
        if (!validationResult.isValid) {
            logger.error("Validation failed: ${validationResult.errors}")
            return PublishResult.validationFailed(validationResult.errors)
        }

        // Publish event
        val envelope = EventEnvelope(
            event = event,
            busName = busName
        )

        try {
            eventPublisher.publishEvent(envelope)

            // Store idempotency key
            if (idempotencyKey != null) {
                storeIdempotencyKey(idempotencyKey)
            }

            logger.info("Event published successfully: busName=$busName, eventId=${event.id}")
            return PublishResult.success(event.id)

        } catch (e: Exception) {
            logger.error("Failed to publish event: ${event.id}", e)
            return PublishResult.error("Failed to publish: ${e.message}")
        }
    }
    
    @Transactional
    fun publishBatch(
        busName: String,
        events: List<CloudEvent>,
        accountId: String = "default"
    ): BatchPublishResult {
        if (events.isEmpty()) {
            return BatchPublishResult.empty()
        }
        
        if (events.size > 100) {
            return BatchPublishResult.error("Batch size exceeds maximum of 100")
        }
        
        val results = mutableListOf<PublishResult>()
        
        events.forEach { event ->
            val result = publish(busName, event, accountId = accountId)
            results.add(result)
        }
        
        val successCount = results.count { it.success }
        val failureCount = results.count { !it.success }
        
        logger.info("Batch publish completed: success=$successCount, failure=$failureCount")
        
        return BatchPublishResult(
            totalCount = events.size,
            successCount = successCount,
            failureCount = failureCount,
            results = results
        )
    }
    
    private fun isDuplicate(idempotencyKey: String): Boolean {
        val record = idempotencyStore[idempotencyKey]
        return if (record != null) {
            // TTL 체크: 24시간 경과한 경우 제거
            if (Instant.now().isAfter(record.expiresAt)) {
                idempotencyStore.remove(idempotencyKey)
                false
            } else {
                true
            }
        } else {
            false
        }
    }

    private fun storeIdempotencyKey(idempotencyKey: String) {
        val expiresAt = Instant.now().plusSeconds(24 * 60 * 60) // 24 hours
        idempotencyStore[idempotencyKey] = IdempotencyRecord(idempotencyKey, expiresAt)

        // 주기적으로 만료된 키 정리 (간단한 구현)
        cleanupExpiredKeys()
    }

    private fun cleanupExpiredKeys() {
        val now = Instant.now()
        idempotencyStore.entries.removeIf { it.value.expiresAt.isBefore(now) }
    }
}

// Results
sealed class PublishResult(
    val success: Boolean,
    val eventId: String? = null,
    val message: String? = null,
    val errors: List<String>? = null
) {
    companion object {
        fun success(eventId: String) = Success(eventId)
        fun duplicate(eventId: String) = Duplicate(eventId)
        fun validationFailed(errors: List<String>) = ValidationFailed(errors)
        fun rateLimitExceeded() = RateLimitExceeded()
        fun error(message: String) = Error(message)
    }
    
    class Success(eventId: String) : PublishResult(true, eventId, "Event published successfully")
    class Duplicate(eventId: String) : PublishResult(true, eventId, "Duplicate event (idempotent)")
    class ValidationFailed(errors: List<String>) : PublishResult(false, errors = errors)
    class RateLimitExceeded : PublishResult(false, message = "Rate limit exceeded")
    class Error(message: String) : PublishResult(false, message = message)
}

data class BatchPublishResult(
    val totalCount: Int,
    val successCount: Int,
    val failureCount: Int,
    val results: List<PublishResult>
) {
    companion object {
        fun empty() = BatchPublishResult(0, 0, 0, emptyList())
        fun error(message: String) = BatchPublishResult(
            0, 0, 0,
            listOf(PublishResult.error(message))
        )
    }
}

// Exceptions
class EventBusNotFoundException(message: String) : RuntimeException(message)

// Idempotency
data class IdempotencyRecord(
    val key: String,
    val expiresAt: Instant
)