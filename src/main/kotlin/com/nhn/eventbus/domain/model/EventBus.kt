package com.nhn.eventbus.domain.model

import jakarta.persistence.*
import org.springframework.data.annotation.CreatedDate
import org.springframework.data.annotation.LastModifiedDate
import org.springframework.data.jpa.domain.support.AuditingEntityListener
import java.time.Instant

@Entity
@Table(name = "event_buses")
@EntityListeners(AuditingEntityListener::class)
data class EventBus(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
    
    @Column(unique = true, nullable = false)
    val name: String,
    
    val description: String? = null,
    
    @Column(name = "account_id", nullable = false)
    val accountId: String,
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    val status: BusStatus = BusStatus.ACTIVE,
    
    @CreatedDate
    @Column(nullable = false, updatable = false)
    var createdAt: Instant? = null,

    @LastModifiedDate
    @Column(nullable = false)
    var updatedAt: Instant? = null,
    
    @OneToMany(mappedBy = "eventBus", cascade = [CascadeType.ALL])
    val rules: MutableList<EventRule> = mutableListOf()
)

enum class BusStatus {
    ACTIVE, ARCHIVED, DELETED
}