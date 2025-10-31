package com.nhn.eventbus

import com.nhn.eventbus.domain.model.*
import com.nhn.eventbus.domain.repository.EventBusRepository
import com.nhn.eventbus.domain.repository.EventRuleRepository
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import org.slf4j.LoggerFactory
import org.springframework.boot.CommandLineRunner
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Profile

@Configuration
@Profile("!test")
class DataInitializer {

    private val logger = LoggerFactory.getLogger(DataInitializer::class.java)
    private val objectMapper = jacksonObjectMapper()

    @Bean
    fun initData(
        eventBusRepository: EventBusRepository,
        ruleRepository: EventRuleRepository
    ) = CommandLineRunner {
        logger.info("Initializing sample data...")

        // Create default event bus
        val defaultBus = EventBus(
            name = "default",
            description = "Default event bus",
            accountId = "default",
            status = BusStatus.ACTIVE
        )
        eventBusRepository.save(defaultBus)

        // Create orders event bus
        val ordersBus = EventBus(
            name = "orders",
            description = "Orders event bus",
            accountId = "default",
            status = BusStatus.ACTIVE
        )
        eventBusRepository.save(ordersBus)

        // Create sample rule for orders
        val orderCreatedPattern = objectMapper.readTree("""
            {
              "type": ["order.created"],
              "data": {
                "amount": [{"numeric": [">", 100]}]
              }
            }
        """.trimIndent())

        val highValueOrderRule = EventRule(
            name = "high-value-orders",
            eventBus = ordersBus,
            eventPattern = orderCreatedPattern,
            status = RuleStatus.ENABLED,
            priority = 10
        )

        // Add HTTP target
        val httpTargetConfig = objectMapper.readTree("""
            {
              "url": "http://localhost:8080/webhook/high-value-order",
              "method": "POST"
            }
        """.trimIndent())

        val httpTarget = EventTarget(
            rule = highValueOrderRule,
            type = TargetType.HTTP,
            configuration = httpTargetConfig,
            maxRetryAttempts = 3,
            status = TargetStatus.ACTIVE
        )
        highValueOrderRule.targets.add(httpTarget)

        ruleRepository.save(highValueOrderRule)

        logger.info("Sample data initialized successfully")
    }
}
