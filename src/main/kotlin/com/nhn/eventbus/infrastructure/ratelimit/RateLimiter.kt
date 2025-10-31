package com.nhn.eventbus.infrastructure.ratelimit

import io.github.bucket4j.Bucket
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import java.time.Duration
import java.util.concurrent.ConcurrentHashMap

interface RateLimiter {
    fun tryAcquire(key: String): Boolean
    fun tryAcquire(key: String, tokens: Long): Boolean
}

/**
 * 로컬 메모리 기반 Rate Limiter
 * Bucket4j 라이브러리를 사용한 Token Bucket 알고리즘 구현
 */
@Component
class InMemoryRateLimiter : RateLimiter {
    private val logger = LoggerFactory.getLogger(InMemoryRateLimiter::class.java)
    private val buckets = ConcurrentHashMap<String, Bucket>()

    // 기본: 초당 1000 요청, 버스트 5000
    private val defaultLimit = RateLimitConfig(
        requestsPerSecond = 1000L,
        burstCapacity = 5000L
    )

    override fun tryAcquire(key: String): Boolean {
        return tryAcquire(key, 1)
    }

    override fun tryAcquire(key: String, tokens: Long): Boolean {
        val bucket = buckets.computeIfAbsent(key) { createBucket(defaultLimit) }
        val result = bucket.tryConsume(tokens)

        if (!result) {
            logger.warn("Rate limit exceeded for key: $key")
        }

        return result
    }

    private fun createBucket(config: RateLimitConfig): Bucket {
        return Bucket.builder()
            .addLimit { limit ->
                limit
                    .capacity(config.burstCapacity)
                    .refillIntervally(config.requestsPerSecond, Duration.ofSeconds(1))
            }
            .build()
    }

    /**
     * 특정 키에 대한 Rate Limit 설정 업데이트
     */
    fun updateLimit(key: String, config: RateLimitConfig) {
        buckets[key] = createBucket(config)
        logger.info("Updated rate limit for key: $key, config: $config")
    }

    /**
     * 특정 키의 Rate Limit 상태 초기화
     */
    fun reset(key: String) {
        buckets.remove(key)
        logger.info("Reset rate limit for key: $key")
    }

    /**
     * 모든 Rate Limit 상태 초기화
     */
    fun resetAll() {
        val count = buckets.size
        buckets.clear()
        logger.info("Reset all rate limits. Cleared $count buckets")
    }

    /**
     * 현재 관리 중인 키 개수 반환
     */
    fun getBucketCount(): Int = buckets.size
}

data class RateLimitConfig(
    val requestsPerSecond: Long,
    val burstCapacity: Long
)