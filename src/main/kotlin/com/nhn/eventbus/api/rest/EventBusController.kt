package com.nhn.eventbus.api.rest

import com.nhn.eventbus.domain.model.BusStatus
import com.nhn.eventbus.domain.model.EventBus
import com.nhn.eventbus.domain.repository.EventBusRepository
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/v1/event-buses")
class EventBusController(
    private val eventBusRepository: EventBusRepository
) {
    private val logger = LoggerFactory.getLogger(EventBusController::class.java)

    @PostMapping
    fun createEventBus(
        @RequestHeader(value = "X-Account-Id", required = false, defaultValue = "default") accountId: String,
        @RequestBody request: CreateEventBusRequest
    ): ResponseEntity<EventBusResponse> {
        logger.info("Creating event bus: name=${request.name}, accountId=$accountId")
        
        // Check if bus already exists
        if (eventBusRepository.findByNameAndAccountId(request.name, accountId).isPresent) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(
                EventBusResponse(
                    success = false,
                    message = "Event bus already exists: ${request.name}"
                )
            )
        }
        
        val eventBus = EventBus(
            name = request.name,
            description = request.description,
            accountId = accountId,
            status = BusStatus.ACTIVE
        )
        
        val saved = eventBusRepository.save(eventBus)

        logger.info("Event bus created: id=${saved.id}, name=${saved.name}")

        return ResponseEntity.status(HttpStatus.CREATED).body(
            EventBusResponse(
                success = true,
                message = "Event bus created successfully",
                eventBus = saved.toDto()
            )
        )
    }
    
    @GetMapping
    fun listEventBuses(
        @RequestHeader(value = "X-Account-Id", required = false, defaultValue = "default") accountId: String
    ): ResponseEntity<List<EventBusDto>> {
        val buses = eventBusRepository.findByAccountId(accountId)
        return ResponseEntity.ok(buses.map { it.toDto() })
    }
    
    @GetMapping("/{name}")
    fun getEventBus(
        @PathVariable name: String,
        @RequestHeader(value = "X-Account-Id", required = false, defaultValue = "default") accountId: String
    ): ResponseEntity<EventBusDto> {
        val bus = eventBusRepository.findByNameAndAccountId(name, accountId)
            .orElseThrow { EventBusNotFoundException("Event bus not found: $name") }
        
        return ResponseEntity.ok(bus.toDto())
    }
    
    @DeleteMapping("/{name}")
    fun deleteEventBus(
        @PathVariable name: String,
        @RequestHeader(value = "X-Account-Id", required = false, defaultValue = "default") accountId: String
    ): ResponseEntity<EventBusResponse> {
        val bus = eventBusRepository.findByNameAndAccountId(name, accountId)
            .orElseThrow { EventBusNotFoundException("Event bus not found: $name") }
        
        eventBusRepository.delete(bus)

        logger.info("Event bus deleted: name=$name")

        return ResponseEntity.ok(
            EventBusResponse(
                success = true,
                message = "Event bus deleted successfully"
            )
        )
    }
}

// DTOs
data class CreateEventBusRequest(
    val name: String,
    val description: String? = null
)

data class EventBusResponse(
    val success: Boolean,
    val message: String? = null,
    val eventBus: EventBusDto? = null
)

data class EventBusDto(
    val id: Long,
    val name: String,
    val description: String?,
    val status: String,
    val createdAt: String?
)

fun EventBus.toDto() = EventBusDto(
    id = id!!,
    name = name,
    description = description,
    status = status.name,
    createdAt = createdAt?.toString()
)

class EventBusNotFoundException(message: String) : RuntimeException(message)