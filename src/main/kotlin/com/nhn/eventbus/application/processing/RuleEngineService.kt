package com.nhn.eventbus.application.processing

import com.nhn.eventbus.domain.model.*
import com.nhn.eventbus.domain.repository.EventRuleRepository
import com.nhn.eventbus.infrastructure.messaging.EventPublisher
import com.fasterxml.jackson.databind.JsonNode
import com.jayway.jsonpath.DocumentContext
import com.jayway.jsonpath.JsonPath
import com.jayway.jsonpath.PathNotFoundException
import org.slf4j.LoggerFactory
import org.springframework.context.event.EventListener
import org.springframework.scheduling.annotation.Async
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

private val logger = LoggerFactory.getLogger(RuleEngineService::class.java)

@Service
class RuleEngineService(
    private val ruleRepository: EventRuleRepository,
    private val eventPublisher: EventPublisher,
    private val patternMatcher: PatternMatcher
) {
    
    @EventListener
    fun handleEvent(envelope: EventEnvelope) {
        // 트랜잭션 내에서 rules를 미리 조회하고 targets까지 fetch join으로 로드
        val matchedRules = findMatchedRules(envelope)
        matchedRules.forEach { rule ->
            processAsync(envelope, rule) // 비동기 호출
        }
    }

    @Transactional(readOnly = true)
    fun findMatchedRules(envelope: EventEnvelope): List<EventRule> {
        val rules = ruleRepository.findByEventBusNameAndStatus(envelope.busName, RuleStatus.ENABLED)
        return rules.filter { patternMatcher.matches(envelope.event, it.eventPattern) }
    }

    @Async
    fun processAsync(envelope: EventEnvelope, rule: EventRule) {
        // 여기서는 이미 rule.targets가 초기화된 상태로 전달됨
        routeToTargets(envelope.event, rule)
    }

    private fun routeToTargets(event: CloudEvent, rule: EventRule) {
        rule.targets
            .filter { it.status == TargetStatus.ACTIVE }
            .forEach { target ->
                val routedEvent = RoutedEvent(
                    event = event,
                    ruleId = rule.id!!,
                    targetId = target.id!!,
                    targetType = target.type,
                    targetConfig = target.configuration
                )
                eventPublisher.publishRoutedEvent(routedEvent)
                logger.debug("Routed event to target: targetId=${target.id}, type=${target.type}")
            }
    }
}