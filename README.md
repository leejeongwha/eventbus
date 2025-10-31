# EventBus Project

Kotlin으로 구현된 이벤트 기반 아키텍처 시스템입니다.

## 기술 스택

- **Language**: Kotlin 1.9.25
- **Framework**: Spring Boot 3.5.7
- **JDK**: Java 21
- **Database**: H2 (In-Memory)
- **Build Tool**: Gradle 8.14.3

## 주요 기능

- 이벤트 버스 관리
- CloudEvent 표준 지원
- 이벤트 라우팅 규칙 엔진
- Rate Limiting (메모리 기반 - Bucket4j)
- Idempotency 관리 (메모리 기반)
- Circuit Breaker (Resilience4j)
- JPA Auditing

## 프로젝트 구조

```
src/main/kotlin/com/nhn/eventbus/
├── api/rest/                    # REST API 컨트롤러
├── application/
│   ├── delivery/                # 이벤트 전달 서비스
│   ├── ingestion/               # 이벤트 수집 서비스
│   └── processing/              # 이벤트 처리 로직
├── domain/
│   ├── model/                   # 도메인 모델 (JPA 엔티티)
│   └── repository/              # JPA 리포지토리
└── infrastructure/
    ├── messaging/               # 이벤트 발행
    └── ratelimit/               # Rate Limiting
```

## 실행 방법

### 1. Gradle로 실행

```bash
# 빌드
./gradlew build -x test

# 실행
./gradlew bootRun
```

### 3. JAR 파일로 실행

```bash
./gradlew bootJar
java -jar build/libs/eventbus-0.0.1-SNAPSHOT.jar
```

## API 엔드포인트

### 애플리케이션 정보

- **서버 포트**: 8080
- **H2 Console**: http://localhost:8080/h2-console
  - JDBC URL: `jdbc:h2:mem:cloudevents`
  - Username: `sa`
  - Password: (비어있음)

### Health Check

- **Health**: http://localhost:8080/actuator/health
- **Metrics**: http://localhost:8080/actuator/metrics
- **Prometheus**: http://localhost:8080/actuator/prometheus

### Event Bus API

- `POST /api/v1/event-buses` - 이벤트 버스 생성
- `GET /api/v1/event-buses` - 이벤트 버스 목록 조회
- `GET /api/v1/event-buses/{name}` - 특정 이벤트 버스 조회
- `DELETE /api/v1/event-buses/{name}` - 이벤트 버스 삭제

### Event Ingestion API

- `POST /api/v1/events/publish` - 이벤트 발행
- `POST /api/v1/events/batch` - 배치 이벤트 발행

### Event Rule API

- `POST /api/v1/rules` - 라우팅 규칙 생성
- `GET /api/v1/rules` - 라우팅 규칙 목록 조회
- `GET /api/v1/rules/{id}` - 특정 규칙 조회
- `PUT /api/v1/rules/{id}` - 규칙 수정
- `DELETE /api/v1/rules/{id}` - 규칙 삭제

### 호출 예시

```bash
curl -X POST http://localhost:8080/api/v1/events/publish \
  -H "Content-Type: application/json" \
  -H "X-Event-Bus: orders" \
  -d '{
    "source": "order-service",
    "type": "order.created",
    "data": {
      "order_id": "ORD-123",
      "amount": 150.00,
      "customer_id": "CUST-456"
    }
  }'
```
