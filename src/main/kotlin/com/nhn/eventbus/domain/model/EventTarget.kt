package com.nhn.eventbus.domain.model

import com.fasterxml.jackson.databind.JsonNode
import jakarta.persistence.*
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import org.springframework.data.annotation.CreatedDate
import org.springframework.data.jpa.domain.support.AuditingEntityListener
import java.time.Instant

@Entity
@Table(name = "event_targets")
@EntityListeners(AuditingEntityListener::class)
data class EventTarget(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "rule_id", nullable = false)
    val rule: EventRule,
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    val type: TargetType,
    
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "json", nullable = false)
    val configuration: JsonNode,
    
    @Column(name = "max_retry_attempts")
    val maxRetryAttempts: Int = 3,
    
    @Column(name = "retry_interval_seconds")
    val retryIntervalSeconds: Int = 60,
    
    @Column(name = "dlq_topic")
    val dlqTopic: String? = null,
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    val status: TargetStatus = TargetStatus.ACTIVE,
    
    @CreatedDate
    @Column(nullable = false, updatable = false)
    var createdAt: Instant? = null
)

enum class TargetType {
    HTTP,
    LAMBDA,
    QUEUE,
    EMAIL,
    WEBHOOK,
    SLACK
}

enum class TargetStatus {
    ACTIVE, DISABLED
}