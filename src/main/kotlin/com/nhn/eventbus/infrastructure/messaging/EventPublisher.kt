package com.nhn.eventbus.infrastructure.messaging

import com.nhn.eventbus.domain.model.EventEnvelope
import com.nhn.eventbus.domain.model.RoutedEvent

/**
 * 메시징 추상화 인터페이스
 * 구현체: SpringEventPublisher (Spring ApplicationEventPublisher 사용)
 */
interface EventPublisher {
    /**
     * 이벤트 버스에 이벤트 발행
     */
    fun publishEvent(envelope: EventEnvelope)
    
    /**
     * 라우팅된 이벤트를 타겟별 채널로 발행
     */
    fun publishRoutedEvent(routedEvent: RoutedEvent)
    
    /**
     * DLQ로 이벤트 전송
     */
    fun publishToDLQ(routedEvent: RoutedEvent, error: String)
}