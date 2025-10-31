package com.nhn.eventbus.api.rest

import com.nhn.eventbus.application.ingestion.EventIngestionService
import com.nhn.eventbus.application.ingestion.PublishResult
import com.nhn.eventbus.application.ingestion.BatchPublishResult
import com.nhn.eventbus.domain.model.CloudEvent
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

private val logger = LoggerFactory.getLogger(EventIngestionController::class.java)

@RestController
@RequestMapping("/api/v1/events")
class EventIngestionController(
    private val ingestionService: EventIngestionService
) {
    
    @PostMapping("/publish")
    fun publishEvent(
        @RequestHeader("X-Event-Bus") busName: String,
        @RequestHeader(value = "X-Idempotency-Key", required = false) idempotencyKey: String?,
        @RequestHeader(value = "X-Account-Id", required = false, defaultValue = "default") accountId: String,
        @RequestBody event: CloudEvent
    ): ResponseEntity<PublishResponse> {
        logger.info("Received event: busName=$busName, eventId=${event.id}, type=${event.type}")
        
        val result = ingestionService.publish(busName, event, idempotencyKey, accountId)
        
        return when (result) {
            is PublishResult.Success -> ResponseEntity.ok(
                PublishResponse(
                    success = true,
                    eventId = result.eventId,
                    message = result.message
                )
            )
            is PublishResult.Duplicate -> ResponseEntity.ok(
                PublishResponse(
                    success = true,
                    eventId = result.eventId,
                    message = result.message
                )
            )
            is PublishResult.ValidationFailed -> ResponseEntity.badRequest().body(
                PublishResponse(
                    success = false,
                    message = "Validation failed",
                    errors = result.errors
                )
            )
            is PublishResult.RateLimitExceeded -> ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(
                PublishResponse(
                    success = false,
                    message = result.message
                )
            )
            is PublishResult.Error -> ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(
                PublishResponse(
                    success = false,
                    message = result.message
                )
            )
        }
    }
    
    @PostMapping("/batch")
    fun publishBatch(
        @RequestHeader("X-Event-Bus") busName: String,
        @RequestHeader(value = "X-Account-Id", required = false, defaultValue = "default") accountId: String,
        @RequestBody events: List<CloudEvent>
    ): ResponseEntity<BatchPublishResponse> {
        logger.info("Received batch: busName=$busName, count=${events.size}")
        
        val result = ingestionService.publishBatch(busName, events, accountId)
        
        return ResponseEntity.ok(
            BatchPublishResponse(
                totalCount = result.totalCount,
                successCount = result.successCount,
                failureCount = result.failureCount,
                results = result.results.map { publishResult ->
                    PublishResponse(
                        success = publishResult.success,
                        eventId = publishResult.eventId,
                        message = publishResult.message,
                        errors = publishResult.errors
                    )
                }
            )
        )
    }
}

data class PublishResponse(
    val success: Boolean,
    val eventId: String? = null,
    val message: String? = null,
    val errors: List<String>? = null
)

data class BatchPublishResponse(
    val totalCount: Int,
    val successCount: Int,
    val failureCount: Int,
    val results: List<PublishResponse>
)