package com.nhn.eventbus.application.delivery.handlers

import com.nhn.eventbus.application.delivery.DeliveryResult
import com.nhn.eventbus.application.delivery.TargetDeliveryHandler
import com.nhn.eventbus.domain.model.RoutedEvent
import com.nhn.eventbus.domain.model.TargetType
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import org.springframework.web.reactive.function.client.WebClient
import java.time.Duration

private val logger = LoggerFactory.getLogger(WebhookTargetHandler::class.java)

@Component
class WebhookTargetHandler(
    private val webClient: WebClient
) : TargetDeliveryHandler {
    
    override fun supportedType() = TargetType.WEBHOOK
    
    override fun deliver(routedEvent: RoutedEvent): DeliveryResult {
        val config = routedEvent.targetConfig
        val webhookUrl = config.get("url").asText()
        
        // Add webhook-specific headers
        val headers = mutableMapOf<String, String>()
        headers["X-CloudEvents-Id"] = routedEvent.event.id
        headers["X-CloudEvents-Source"] = routedEvent.event.source
        headers["X-CloudEvents-Type"] = routedEvent.event.type
        
        // Add custom headers if configured
        config.get("headers")?.fields()?.forEach { (key, value) ->
            headers[key] = value.asText()
        }
        
        return try {
            webClient.post()
                .uri(webhookUrl)
                .headers { httpHeaders ->
                    headers.forEach { (key, value) ->
                        httpHeaders.add(key, value)
                    }
                }
                .bodyValue(routedEvent.event)
                .retrieve()
                .bodyToMono(String::class.java)
                .timeout(Duration.ofSeconds(30))
                .block()
            
            logger.info("Webhook delivery successful: url=$webhookUrl")
            DeliveryResult.success()
        } catch (e: Exception) {
            logger.error("Webhook delivery failed: url=$webhookUrl", e)
            DeliveryResult.failure(e.message ?: "Webhook delivery failed")
        }
    }
}