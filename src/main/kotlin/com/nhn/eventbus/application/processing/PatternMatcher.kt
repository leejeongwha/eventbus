package com.nhn.eventbus.application.processing

import com.nhn.eventbus.domain.model.CloudEvent
import com.fasterxml.jackson.databind.JsonNode
import com.jayway.jsonpath.DocumentContext
import com.jayway.jsonpath.JsonPath
import com.jayway.jsonpath.PathNotFoundException
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component

private val logger = LoggerFactory.getLogger(PatternMatcher::class.java)

@Component
class PatternMatcher {
    
    fun matches(event: CloudEvent, pattern: JsonNode): Boolean {
        try {
            // Source matching
            if (pattern.has("source")) {
                if (!matchesStringPattern(event.source, pattern.get("source"))) {
                    return false
                }
            }
            
            // Type matching
            if (pattern.has("type")) {
                if (!matchesStringPattern(event.type, pattern.get("type"))) {
                    return false
                }
            }
            
            // Subject matching
            if (pattern.has("subject") && event.subject != null) {
                if (!matchesStringPattern(event.subject, pattern.get("subject"))) {
                    return false
                }
            }
            
            // Data field matching
            if (pattern.has("data") && event.data != null) {
                if (!matchesDataPattern(event.data, pattern.get("data"))) {
                    return false
                }
            }
            
            return true
        } catch (e: Exception) {
            logger.error("Pattern matching failed", e)
            return false
        }
    }
    
    private fun matchesStringPattern(value: String, pattern: JsonNode): Boolean {
        return when {
            pattern.isArray -> {
                // ["exact-match-1", "exact-match-2"]
                pattern.any { it.asText() == value }
            }
            pattern.isObject -> {
                when {
                    pattern.has("prefix") -> value.startsWith(pattern.get("prefix").asText())
                    pattern.has("suffix") -> value.endsWith(pattern.get("suffix").asText())
                    pattern.has("anything-but") -> {
                        val excluded = pattern.get("anything-but")
                        !excluded.any { it.asText() == value }
                    }
                    else -> false
                }
            }
            else -> value == pattern.asText()
        }
    }
    
    private fun matchesDataPattern(data: JsonNode, pattern: JsonNode): Boolean {
        val context = JsonPath.parse(data.toString())
        
        pattern.fields().forEach { (fieldName, fieldPattern) ->
            val fieldPath = "$.$fieldName"
            
            try {
                val value: Any? = context.read(fieldPath)
                
                if (!matchesValuePattern(value, fieldPattern)) {
                    return false
                }
            } catch (e: PathNotFoundException) {
                return false
            }
        }
        
        return true
    }
    
    private fun matchesValuePattern(value: Any?, pattern: JsonNode): Boolean {
        if (value == null) return false
        
        if (pattern.isArray) {
            return pattern.any { item ->
                when {
                    item.has("numeric") -> matchesNumericPattern(value, item.get("numeric"))
                    item.has("exists") -> item.get("exists").asBoolean()
                    else -> matchesDirectValue(value, item)
                }
            }
        }
        
        return matchesDirectValue(value, pattern)
    }
    
    private fun matchesDirectValue(value: Any, pattern: JsonNode): Boolean {
        return when (value) {
            is Number -> value.toDouble() == pattern.asDouble()
            is String -> value == pattern.asText()
            is Boolean -> value == pattern.asBoolean()
            else -> false
        }
    }
    
    private fun matchesNumericPattern(value: Any, numericPattern: JsonNode): Boolean {
        if (value !is Number) return false
        
        val numValue = value.toDouble()
        
        // Pattern: [">", 100] or [">=", 100, "<=", 1000]
        var i = 0
        while (i < numericPattern.size()) {
            if (i + 1 >= numericPattern.size()) break
            
            val operator = numericPattern.get(i).asText()
            val compareValue = numericPattern.get(i + 1).asDouble()
            
            val matches = when (operator) {
                ">" -> numValue > compareValue
                ">=" -> numValue >= compareValue
                "<" -> numValue < compareValue
                "<=" -> numValue <= compareValue
                "=" -> numValue == compareValue
                else -> false
            }
            
            if (!matches) return false
            
            i += 2
        }
        
        return true
    }
}