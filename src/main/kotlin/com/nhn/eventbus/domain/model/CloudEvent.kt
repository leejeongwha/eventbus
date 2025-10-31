package com.nhn.eventbus.domain.model

import com.fasterxml.jackson.databind.JsonNode
import java.time.Instant
import java.util.*

/**
 * CloudEvents 1.0 표준 준수
 * https://github.com/cloudevents/spec/blob/v1.0.2/cloudevents/spec.md
 */
data class CloudEvent(
    // Required
    val id: String = UUID.randomUUID().toString(),
    val source: String,
    val specVersion: String = "1.0",
    val type: String,
    
    // Optional
    val dataContentType: String? = "application/json",
    val dataSchema: String? = null,
    val subject: String? = null,
    val time: Instant = Instant.now(),
    
    // Data
    val data: JsonNode? = null,
    
    // Extensions
    val extensions: Map<String, String> = emptyMap()
) {
    companion object {
        const val SPEC_VERSION = "1.0"
    }
}

// 이벤트 래핑 클래스 (내부 전송용)
data class EventEnvelope(
    val event: CloudEvent,
    val busName: String,
    val timestamp: Instant = Instant.now()
)

// 라우팅된 이벤트
data class RoutedEvent(
    val event: CloudEvent,
    val ruleId: Long,
    val targetId: Long,
    val targetType: TargetType,
    val targetConfig: JsonNode,
    val attemptCount: Int = 0,
    val routedAt: Instant = Instant.now()
)