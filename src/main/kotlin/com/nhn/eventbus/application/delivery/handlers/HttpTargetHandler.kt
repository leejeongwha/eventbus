package com.nhn.eventbus.application.delivery.handlers

import com.nhn.eventbus.application.delivery.DeliveryResult
import com.nhn.eventbus.application.delivery.TargetDeliveryHandler
import com.nhn.eventbus.domain.model.RoutedEvent
import com.nhn.eventbus.domain.model.TargetType
import io.github.resilience4j.circuitbreaker.CircuitBreaker
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry
import org.slf4j.LoggerFactory
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.web.reactive.function.client.WebClient
import org.springframework.web.reactive.function.client.WebClientResponseException
import java.time.Duration

private val logger = LoggerFactory.getLogger(HttpTargetHandler::class.java)

@Component
class HttpTargetHandler(
    private val webClientBuilder: WebClient.Builder,
    private val circuitBreakerRegistry: CircuitBreakerRegistry
) : TargetDeliveryHandler {
    
    private val webClient = webClientBuilder
        .defaultHeader("Content-Type", MediaType.APPLICATION_JSON_VALUE)
        .build()
    
    override fun supportedType() = TargetType.HTTP
    
    override fun deliver(routedEvent: RoutedEvent): DeliveryResult {
        val config = routedEvent.targetConfig
        val url = config.get("url").asText()
        val method = config.get("method")?.asText() ?: "POST"
        val timeoutSeconds = config.get("timeoutSeconds")?.asLong() ?: 30L
        
        logger.debug("Delivering to HTTP endpoint: url=$url, method=$method")
        
        val circuitBreaker = circuitBreakerRegistry.circuitBreaker(url)
        
        return try {
            circuitBreaker.executeSupplier {
                val response = webClient
                    .method(org.springframework.http.HttpMethod.valueOf(method))
                    .uri(url)
                    .bodyValue(routedEvent.event)
                    .retrieve()
                    .bodyToMono(String::class.java)
                    .timeout(Duration.ofSeconds(timeoutSeconds))
                    .block()
                
                logger.info("HTTP delivery successful: url=$url, status=200")
                DeliveryResult.success(response)
            }
        } catch (e: WebClientResponseException) {
            logger.error("HTTP delivery failed: url=$url, status=${e.statusCode}, body=${e.responseBodyAsString}")
            DeliveryResult.failure("HTTP ${e.statusCode}: ${e.responseBodyAsString}")
        } catch (e: Exception) {
            logger.error("HTTP delivery exception: url=$url", e)
            DeliveryResult.failure(e.message ?: "Unknown error")
        }
    }
}