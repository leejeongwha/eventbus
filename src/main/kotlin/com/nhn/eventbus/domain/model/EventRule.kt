package com.nhn.eventbus.domain.model

import com.fasterxml.jackson.databind.JsonNode
import jakarta.persistence.*
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import org.springframework.data.annotation.CreatedDate
import org.springframework.data.annotation.LastModifiedDate
import org.springframework.data.jpa.domain.support.AuditingEntityListener
import java.time.Instant

@Entity
@Table(name = "event_rules")
@EntityListeners(AuditingEntityListener::class)
data class EventRule(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
    
    @Column(nullable = false)
    val name: String,
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "event_bus_id", nullable = false)
    val eventBus: EventBus,
    
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "event_pattern", columnDefinition = "json", nullable = false)
    val eventPattern: JsonNode,
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    val status: RuleStatus = RuleStatus.ENABLED,
    
    @Column(nullable = false)
    val priority: Int = 0,
    
    @CreatedDate
    @Column(nullable = false, updatable = false)
    var createdAt: Instant? = null,

    @LastModifiedDate
    @Column(nullable = false)
    var updatedAt: Instant? = null,
    
    @OneToMany(mappedBy = "rule", cascade = [CascadeType.ALL], orphanRemoval = true)
    val targets: MutableList<EventTarget> = mutableListOf()
)

enum class RuleStatus {
    ENABLED, DISABLED
}