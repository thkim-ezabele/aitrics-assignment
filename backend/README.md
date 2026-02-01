# AITRICS Vital Monitoring System

환자 Vital Signs 데이터 관리 및 Rule 기반 위험도 스코어링 REST API

## 기술 스택

- **Language**: Kotlin 2.0
- **Framework**: Spring Boot 3.2.x
- **Database**: PostgreSQL 16
- **API Docs**: SpringDoc OpenAPI (Swagger UI)
- **Container**: Docker, docker-compose

## 빠른 시작

### 1. 환경 변수 설정

```bash
cp .env.example .env
# 테스트용 토큰(test-token-12345)이 이미 설정되어 있어 바로 실행 가능
```

### 2. Docker로 실행

```bash
docker-compose up -d
```

### 3. API 문서 접근

- Swagger UI: http://localhost:8080/swagger-ui.html
- OpenAPI Spec: http://localhost:8080/api-docs

### 4. 로그 확인

```bash
# 전체 로그
docker-compose logs -f

# 애플리케이션 로그만
docker-compose logs -f app
```

### 5. 서비스 중지

```bash
docker-compose down

# 볼륨 포함 삭제 (데이터 초기화)
docker-compose down -v
```

## 로컬 개발 (Docker 없이)

### 사전 요구사항

- JDK 21
- PostgreSQL 16 (또는 H2 사용)
- Gradle 8.5+

### 실행

```bash
# 테스트 실행
./gradlew test

# 애플리케이션 실행 (H2 인메모리 DB)
./gradlew :app:bootRun

# PostgreSQL 사용시
DATABASE_URL=jdbc:postgresql://localhost:5432/vital_db \
DATABASE_USER=postgres \
DATABASE_PASSWORD=postgres \
DATABASE_DRIVER=org.postgresql.Driver \
BEARER_TOKEN=your-token \
./gradlew :app:bootRun
```

## API 엔드포인트

| Method | Endpoint | 설명 |
|--------|----------|------|
| POST | /api/v1/patients | 환자 등록 |
| PUT | /api/v1/patients/{id} | 환자 수정 (Optimistic Lock) |
| GET | /api/v1/patients/{id} | 환자 조회 |
| POST | /api/v1/vitals | Vital UPSERT (Optimistic Lock) |
| GET | /api/v1/patients/{id}/vitals | Vital 조회 |
| POST | /api/v1/inference/vital-risk | 위험도 스코어링 |

## 인증

모든 API는 Bearer Token 인증이 필요합니다.

**테스트용 토큰:** `test-token-12345`

```bash
# 환자 조회 예시
curl -H "Authorization: Bearer test-token-12345" \
     http://localhost:8080/api/v1/patients/P001

# 환자 등록 예시
curl -X POST \
     -H "Authorization: Bearer test-token-12345" \
     -H "Content-Type: application/json" \
     -d '{"patient_id":"P001","name":"홍길동","gender":"M","birth_date":"1990-01-15"}' \
     http://localhost:8080/api/v1/patients
```

## Optimistic Lock 설계

### 적용 대상

1. **환자 수정 API** (`PUT /api/v1/patients/{id}`)
2. **Vital 수정** (`POST /api/v1/vitals` - UPDATE 시)

### 동작 방식

1. 클라이언트가 현재 `version` 값을 포함하여 요청
2. 서버에서 DB의 `version`과 비교
3. 일치하면 업데이트 수행 (version + 1)
4. 불일치하면 `409 Conflict` 반환

### 구현 방법

JPA `@Version` 어노테이션을 사용하여 자동 관리

```kotlin
@Entity
class Patient(
    @Version
    val version: Long = 0
)
```

### 충돌 응답 예시

```json
{
  "status": 409,
  "error": "Conflict",
  "message": "Version mismatch: expected 1, but found 2",
  "timestamp": "2024-01-15T10:30:00Z"
}
```

## 환경 변수

| 변수명 | 설명 | 기본값 |
|--------|------|--------|
| DATABASE_URL | DB 연결 URL | jdbc:h2:mem:testdb |
| DATABASE_USER | DB 사용자 | sa |
| DATABASE_PASSWORD | DB 비밀번호 | (없음) |
| DATABASE_DRIVER | DB 드라이버 | org.h2.Driver |
| BEARER_TOKEN | 인증 토큰 | (필수) |
| VITAL_RISK_TIME_WINDOW_HOURS | 위험도 계산 시간 범위 | 24 |
| SERVER_PORT | 서버 포트 | 8080 |
| JAVA_OPTS | JVM 옵션 | -Xmx512m -Xms256m |

## 테스트 실행

```bash
# 전체 테스트
./gradlew test

# 특정 테스트 클래스
./gradlew test --tests "PatientServiceTest"

# 테스트 리포트 확인
open app/build/reports/tests/test/index.html
```

## 프로젝트 구조

```
backend/
├── Dockerfile                 # Multi-stage Docker build
├── docker-compose.yml         # Container orchestration
├── init.sql                   # Database schema
├── .env.example               # Environment template
├── README.md                  # This file
├── app/
│   ├── build.gradle.kts       # Build configuration
│   └── src/
│       ├── main/
│       │   ├── kotlin/com/aitrics/vital/
│       │   │   ├── VitalApplication.kt       # Application entry point
│       │   │   ├── api/                      # REST layer
│       │   │   │   ├── controller/           # REST controllers
│       │   │   │   ├── dto/                  # Request/Response DTOs
│       │   │   │   └── exception/            # Exception handlers
│       │   │   ├── application/              # Business logic
│       │   │   │   └── service/              # Service implementations
│       │   │   ├── domain/                   # Domain layer
│       │   │   │   ├── model/                # Entities
│       │   │   │   ├── repository/           # Repository interfaces
│       │   │   │   └── service/              # Domain services
│       │   │   ├── infrastructure/           # Infrastructure layer
│       │   │   │   ├── config/               # Configuration classes
│       │   │   │   ├── persistence/          # JPA implementations
│       │   │   │   └── security/             # Security config
│       │   │   └── common/                   # Shared utilities
│       │   └── resources/
│       │       └── application.yml           # Application config
│       └── test/
│           └── kotlin/                       # Test classes
├── gradle/
│   └── wrapper/
└── settings.gradle.kts
```

## 위험도 스코어링 규칙

### 위험 조건

| 조건 | 의미 | 정상 범위 |
|------|------|-----------|
| HR > 120 | 심박수 이상 | 60-100 bpm |
| SBP < 90 | 저혈압 | 90-120 mmHg |
| SpO2 < 90 | 산소포화도 저하 | 95-100% |

### 위험도 레벨

| 충족 조건 수 | risk_level | 설명 |
|--------------|------------|------|
| 0 | LOW | 정상 |
| 1-2 | MEDIUM | 주의 필요 |
| >=3 | HIGH | 즉시 조치 필요 |

### 요청 예시

```bash
curl -X POST \
     -H "Authorization: Bearer <your-token>" \
     -H "Content-Type: application/json" \
     -d '{"patientId":"P001"}' \
     http://localhost:8080/api/v1/inference/vital-risk
```

### 응답 예시

```json
{
  "patientId": "P001",
  "riskLevel": "MEDIUM",
  "score": 2,
  "factors": [
    "HR > 120",
    "SpO2 < 90"
  ],
  "evaluatedAt": "2024-01-15T10:30:00Z"
}
```

## 트러블슈팅

### Database Connection 오류

```bash
# PostgreSQL 컨테이너 상태 확인
docker-compose ps

# PostgreSQL 로그 확인
docker-compose logs db

# PostgreSQL 연결 테스트
docker exec -it vital-db psql -U postgres -d vital_db
```

### Application 시작 실패

```bash
# 애플리케이션 로그 확인
docker-compose logs app

# 환경 변수 확인
docker-compose config
```

### 포트 충돌

```bash
# 사용 중인 포트 확인
netstat -an | grep 8080

# 다른 포트로 실행
SERVER_PORT=8081 docker-compose up -d
```

## Health Check

```bash
# Actuator health endpoint
curl http://localhost:8080/actuator/health

# 상세 정보
curl http://localhost:8080/actuator/health | jq
```

## 라이선스

Proprietary - AITRICS Inc.
