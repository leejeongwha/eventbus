package com.nhn.eventbus.api.rest

import com.nhn.eventbus.domain.model.*
import com.nhn.eventbus.domain.repository.EventBusRepository
import com.nhn.eventbus.domain.repository.EventRuleRepository
import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

private val logger = LoggerFactory.getLogger(EventRuleController::class.java)

@RestController
@RequestMapping("/api/v1/event-buses/{busName}/rules")
class EventRuleController(
    private val eventBusRepository: EventBusRepository,
    private val ruleRepository: EventRuleRepository
) {
    
    private val objectMapper = jacksonObjectMapper()
    
    @PostMapping
    fun createRule(
        @PathVariable busName: String,
        @RequestHeader(value = "X-Account-Id", required = false, defaultValue = "default") accountId: String,
        @RequestBody request: CreateRuleRequest
    ): ResponseEntity<RuleResponse> {
        logger.info("Creating rule: busName=$busName, ruleName=${request.name}")
        
        val bus = eventBusRepository.findByNameAndAccountId(busName, accountId)
            .orElseThrow { EventBusNotFoundException("Event bus not found: $busName") }
        
        val rule = EventRule(
            name = request.name,
            eventBus = bus,
            eventPattern = request.eventPattern,
            status = RuleStatus.ENABLED,
            priority = request.priority ?: 0
        )
        
        // Add targets
        request.targets?.forEach { targetRequest ->
            val target = EventTarget(
                rule = rule,
                type = TargetType.valueOf(targetRequest.type),
                configuration = targetRequest.configuration,
                maxRetryAttempts = targetRequest.maxRetryAttempts ?: 3,
                retryIntervalSeconds = targetRequest.retryIntervalSeconds ?: 60,
                status = TargetStatus.ACTIVE
            )
            rule.targets.add(target)
        }
        
        val saved = ruleRepository.save(rule)
        
        logger.info("Rule created: id=${saved.id}, name=${saved.name}")
        
        return ResponseEntity.status(HttpStatus.CREATED).body(
            RuleResponse(
                success = true,
                message = "Rule created successfully",
                rule = saved.toDto()
            )
        )
    }
    
    @GetMapping
    fun listRules(
        @PathVariable busName: String,
        @RequestHeader(value = "X-Account-Id", required = false, defaultValue = "default") accountId: String
    ): ResponseEntity<List<RuleDto>> {
        val bus = eventBusRepository.findByNameAndAccountId(busName, accountId)
            .orElseThrow { EventBusNotFoundException("Event bus not found: $busName") }
        
        val rules = ruleRepository.findByEventBusIdAndStatus(bus.id!!, RuleStatus.ENABLED)
        
        return ResponseEntity.ok(rules.map { it.toDto() })
    }
    
    @GetMapping("/{ruleId}")
    fun getRule(
        @PathVariable busName: String,
        @PathVariable ruleId: Long,
        @RequestHeader(value = "X-Account-Id", required = false, defaultValue = "default") accountId: String
    ): ResponseEntity<RuleDto> {
        val rule = ruleRepository.findById(ruleId)
            .orElseThrow { RuleNotFoundException("Rule not found: $ruleId") }
        
        return ResponseEntity.ok(rule.toDto())
    }
    
    @DeleteMapping("/{ruleId}")
    fun deleteRule(
        @PathVariable busName: String,
        @PathVariable ruleId: Long,
        @RequestHeader(value = "X-Account-Id", required = false, defaultValue = "default") accountId: String
    ): ResponseEntity<RuleResponse> {
        val rule = ruleRepository.findById(ruleId)
            .orElseThrow { RuleNotFoundException("Rule not found: $ruleId") }
        
        ruleRepository.delete(rule)
        
        logger.info("Rule deleted: id=$ruleId")
        
        return ResponseEntity.ok(
            RuleResponse(
                success = true,
                message = "Rule deleted successfully"
            )
        )
    }
}

// DTOs
data class CreateRuleRequest(
    val name: String,
    val eventPattern: JsonNode,
    val priority: Int? = 0,
    val targets: List<CreateTargetRequest>? = null
)

data class CreateTargetRequest(
    val type: String,
    val configuration: JsonNode,
    val maxRetryAttempts: Int? = 3,
    val retryIntervalSeconds: Int? = 60
)

data class RuleResponse(
    val success: Boolean,
    val message: String? = null,
    val rule: RuleDto? = null
)

data class RuleDto(
    val id: Long,
    val name: String,
    val eventPattern: JsonNode,
    val status: String,
    val priority: Int,
    val targets: List<TargetDto>
)

data class TargetDto(
    val id: Long,
    val type: String,
    val configuration: JsonNode,
    val maxRetryAttempts: Int,
    val status: String
)

fun EventRule.toDto() = RuleDto(
    id = id!!,
    name = name,
    eventPattern = eventPattern,
    status = status.name,
    priority = priority,
    targets = targets.map { it.toDto() }
)

fun EventTarget.toDto() = TargetDto(
    id = id!!,
    type = type.name,
    configuration = configuration,
    maxRetryAttempts = maxRetryAttempts,
    status = status.name
)

class RuleNotFoundException(message: String) : RuntimeException(message)