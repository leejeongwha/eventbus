package com.nhn.eventbus.domain.repository

import com.nhn.eventbus.domain.model.*
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import java.util.*

@Repository
interface EventBusRepository : JpaRepository<EventBus, Long> {
    fun findByName(name: String): Optional<EventBus>
    fun findByAccountId(accountId: String): List<EventBus>
    fun findByNameAndAccountId(name: String, accountId: String): Optional<EventBus>
}

@Repository
interface EventRuleRepository : JpaRepository<EventRule, Long> {
    fun findByEventBusAndStatus(eventBus: EventBus, status: RuleStatus): List<EventRule>
    
    @Query("SELECT r FROM EventRule r WHERE r.eventBus.name = :busName AND r.status = :status")
    fun findByEventBusNameAndStatus(busName: String, status: RuleStatus): List<EventRule>
    
    fun findByEventBusIdAndStatus(busId: Long, status: RuleStatus): List<EventRule>
}

@Repository
interface EventTargetRepository : JpaRepository<EventTarget, Long> {
    fun findByRuleId(ruleId: Long): List<EventTarget>
    fun findByRuleIdAndStatus(ruleId: Long, status: TargetStatus): List<EventTarget>
}