package com.nhn.eventbus.application.ingestion

import com.nhn.eventbus.domain.model.CloudEvent
import com.fasterxml.jackson.databind.JsonNode
import com.jayway.jsonpath.JsonPath
import com.networknt.schema.JsonSchemaFactory
import com.networknt.schema.SpecVersion
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component

private val logger = LoggerFactory.getLogger(EventValidator::class.java)

@Component
class EventValidator {
    
    fun validate(event: CloudEvent): ValidationResult {
        val errors = mutableListOf<String>()
        
        // Required fields
        if (event.source.isBlank()) {
            errors.add("'source' is required")
        }
        
        if (event.type.isBlank()) {
            errors.add("'type' is required")
        }
        
        if (event.specVersion != CloudEvent.SPEC_VERSION) {
            errors.add("'specVersion' must be ${CloudEvent.SPEC_VERSION}")
        }
        
        // Data validation
        if (event.data != null) {
            try {
                // Basic JSON validation
                if (!event.data.isObject && !event.data.isArray) {
                    errors.add("'data' must be a JSON object or array")
                }
                
                // Schema validation if provided
                if (event.dataSchema != null) {
                    // TODO: Implement schema validation
                    logger.debug("Schema validation not yet implemented for: ${event.dataSchema}")
                }
            } catch (e: Exception) {
                errors.add("Invalid data format: ${e.message}")
            }
        }
        
        // Size validation
        val eventSize = estimateSize(event)
        if (eventSize > MAX_EVENT_SIZE) {
            errors.add("Event size ($eventSize bytes) exceeds maximum of $MAX_EVENT_SIZE bytes")
        }
        
        return if (errors.isEmpty()) {
            ValidationResult.valid()
        } else {
            ValidationResult.invalid(errors)
        }
    }
    
    private fun estimateSize(event: CloudEvent): Int {
        // Rough estimation
        return event.toString().toByteArray().size
    }
    
    companion object {
        const val MAX_EVENT_SIZE = 256 * 1024 // 256 KB
    }
}

data class ValidationResult(
    val isValid: Boolean,
    val errors: List<String> = emptyList()
) {
    companion object {
        fun valid() = ValidationResult(true)
        fun invalid(errors: List<String>) = ValidationResult(false, errors)
    }
}