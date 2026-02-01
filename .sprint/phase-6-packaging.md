# Phase 6: Packaging & Final Docs

> **담당**: DevOps, QA

---

## 목표

Docker 패키징, Swagger 문서화, README 작성 및 최종 QA

---

## 태스크 목록

### 6.1 Dockerfile 작성 (DevOps)

**파일 위치**: `Dockerfile`

```dockerfile
# Build stage
FROM gradle:8.5-jdk21 AS builder

WORKDIR /app

# 의존성 캐싱을 위해 gradle 파일 먼저 복사
COPY build.gradle.kts settings.gradle.kts gradle.properties ./
COPY gradle ./gradle

# 의존성 다운로드
RUN gradle dependencies --no-daemon

# 소스 복사 및 빌드
COPY . .
RUN gradle build -x test --no-daemon

# Runtime stage
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

# 보안: non-root 사용자 생성
RUN addgroup -g 1001 -S appgroup && \
    adduser -u 1001 -S appuser -G appgroup

# JAR 파일 복사
COPY --from=builder /app/app/build/libs/*.jar app.jar

# 소유권 변경
RUN chown -R appuser:appgroup /app

USER appuser

# 헬스체크
HEALTHCHECK --interval=30s --timeout=3s --start-period=10s --retries=3 \
    CMD wget --no-verbose --tries=1 --spider http://localhost:8080/actuator/health || exit 1

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
```

---

### 6.2 docker-compose.yml 작성 (DevOps)

**파일 위치**: `docker-compose.yml`

```yaml
version: '3.8'

services:
  app:
    build:
      context: .
      dockerfile: Dockerfile
    container_name: vital-api
    ports:
      - "${SERVER_PORT:-8080}:8080"
    environment:
      - DATABASE_URL=jdbc:postgresql://db:5432/vital_db
      - DATABASE_USER=${DATABASE_USER:-postgres}
      - DATABASE_PASSWORD=${DATABASE_PASSWORD:-postgres}
      - DATABASE_DRIVER=org.postgresql.Driver
      - BEARER_TOKEN=${BEARER_TOKEN}
      - VITAL_RISK_TIME_WINDOW_HOURS=${VITAL_RISK_TIME_WINDOW_HOURS:-24}
    depends_on:
      db:
        condition: service_healthy
    networks:
      - vital-network
    restart: unless-stopped

  db:
    image: postgres:16-alpine
    container_name: vital-db
    environment:
      - POSTGRES_DB=vital_db
      - POSTGRES_USER=${DATABASE_USER:-postgres}
      - POSTGRES_PASSWORD=${DATABASE_PASSWORD:-postgres}
    volumes:
      - postgres_data:/var/lib/postgresql/data
      - ./init.sql:/docker-entrypoint-initdb.d/init.sql:ro
    ports:
      - "5432:5432"
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U ${DATABASE_USER:-postgres} -d vital_db"]
      interval: 5s
      timeout: 5s
      retries: 5
    networks:
      - vital-network
    restart: unless-stopped

networks:
  vital-network:
    driver: bridge

volumes:
  postgres_data:
```

---

### 6.3 init.sql 작성 (DevOps)

**파일 위치**: `init.sql`

```sql
-- patients 테이블
CREATE TABLE IF NOT EXISTS patients (
    patient_id  VARCHAR(20) PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    gender      VARCHAR(1) NOT NULL CHECK (gender IN ('M', 'F')),
    birth_date  DATE NOT NULL,
    version     BIGINT NOT NULL DEFAULT 0,
    created_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- vitals 테이블
CREATE TABLE IF NOT EXISTS vitals (
    patient_id   VARCHAR(20) NOT NULL,
    recorded_at  TIMESTAMP NOT NULL,
    vital_type   VARCHAR(10) NOT NULL CHECK (vital_type IN ('HR', 'RR', 'SBP', 'DBP', 'SpO2', 'BT')),
    value        DECIMAL(10, 2) NOT NULL,
    version      BIGINT NOT NULL DEFAULT 1,
    created_at   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (patient_id, recorded_at, vital_type),
    FOREIGN KEY (patient_id) REFERENCES patients(patient_id)
);

-- 인덱스
CREATE INDEX IF NOT EXISTS idx_vitals_patient_time ON vitals(patient_id, recorded_at);
CREATE INDEX IF NOT EXISTS idx_vitals_patient_type_time ON vitals(patient_id, vital_type, recorded_at);
```

---

### 6.4 Swagger 설정 (DevOps)

**파일 위치**: `infrastructure/config/OpenApiConfig.kt`

```kotlin
@Configuration
class OpenApiConfig {

    @Bean
    fun customOpenAPI(): OpenAPI {
        return OpenAPI()
            .info(Info()
                .title("AITRICS Vital Monitoring API")
                .version("1.0.0")
                .description("환자 Vital Signs 데이터 관리 및 위험도 스코어링 API")
                .contact(Contact()
                    .name("AITRICS Backend Team")
                    .email("backend@aitrics.com"))
            )
            .addSecurityItem(SecurityRequirement().addList("Bearer Token"))
            .components(Components()
                .addSecuritySchemes("Bearer Token",
                    SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")
                        .description("Bearer Token을 입력하세요")
                )
            )
    }
}
```

**Controller Swagger 어노테이션 예시**:

```kotlin
@RestController
@RequestMapping("/api/v1/patients")
@Tag(name = "Patient", description = "환자 관리 API")
class PatientController(
    private val patientService: PatientService
) {
    @Operation(
        summary = "환자 등록",
        description = "새로운 환자를 등록합니다."
    )
    @ApiResponses(value = [
        ApiResponse(responseCode = "201", description = "등록 성공"),
        ApiResponse(responseCode = "401", description = "인증 실패"),
        ApiResponse(responseCode = "409", description = "이미 존재하는 환자")
    ])
    @PostMapping
    fun register(@Valid @RequestBody request: RegisterPatientRequest): ResponseEntity<PatientResponse> {
        // ...
    }

    @Operation(
        summary = "환자 정보 수정",
        description = "환자 정보를 수정합니다. Optimistic Lock이 적용됩니다."
    )
    @ApiResponses(value = [
        ApiResponse(responseCode = "200", description = "수정 성공"),
        ApiResponse(responseCode = "401", description = "인증 실패"),
        ApiResponse(responseCode = "404", description = "환자 없음"),
        ApiResponse(responseCode = "409", description = "버전 충돌")
    ])
    @PutMapping("/{patientId}")
    fun update(
        @PathVariable patientId: String,
        @Valid @RequestBody request: UpdatePatientRequest
    ): ResponseEntity<PatientResponse> {
        // ...
    }
}
```

---

### 6.5 README.md 작성 (DevOps)

**파일 위치**: `README.md`

```markdown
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

\`\`\`bash
cp .env.example .env
# .env 파일에서 BEARER_TOKEN 설정
\`\`\`

### 2. Docker로 실행

\`\`\`bash
docker-compose up -d
\`\`\`

### 3. API 문서 접근

- Swagger UI: http://localhost:8080/swagger-ui.html
- OpenAPI Spec: http://localhost:8080/api-docs

## API 엔드포인트

| Method | Endpoint | 설명 |
|--------|----------|------|
| POST | /api/v1/patients | 환자 등록 |
| PUT | /api/v1/patients/{id} | 환자 수정 (Optimistic Lock) |
| POST | /api/v1/vitals | Vital UPSERT (Optimistic Lock) |
| GET | /api/v1/patients/{id}/vitals | Vital 조회 |
| POST | /api/v1/inference/vital-risk | 위험도 스코어링 |

## 인증

모든 API는 Bearer Token 인증이 필요합니다.

\`\`\`bash
curl -H "Authorization: Bearer <your-token>" http://localhost:8080/api/v1/patients
\`\`\`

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

\`\`\`kotlin
@Entity
class Patient(
    @Version
    val version: Long = 0
)
\`\`\`

## 환경 변수

| 변수명 | 설명 | 기본값 |
|--------|------|--------|
| DATABASE_URL | DB 연결 URL | jdbc:h2:mem:testdb |
| DATABASE_USER | DB 사용자 | sa |
| DATABASE_PASSWORD | DB 비밀번호 | (없음) |
| BEARER_TOKEN | 인증 토큰 | (필수) |
| VITAL_RISK_TIME_WINDOW_HOURS | 위험도 계산 시간 범위 | 24 |

## 테스트 실행

\`\`\`bash
./gradlew test
\`\`\`

## 프로젝트 구조

\`\`\`
src/main/kotlin/com/aitrics/vital/
├── api/           # REST 컨트롤러, DTO
├── application/   # 비즈니스 서비스
├── domain/        # 엔티티, 리포지토리 인터페이스
├── infrastructure/# JPA 구현체, Security, Config
└── common/        # 공통 유틸리티
\`\`\`
```

---

### 6.6 최종 QA 체크리스트

#### 기능 테스트

- [ ] 환자 등록 API 정상 동작
- [ ] 환자 수정 API - 버전 일치 시 성공
- [ ] 환자 수정 API - 버전 불일치 시 409 반환
- [ ] Vital UPSERT - INSERT 동작
- [ ] Vital UPSERT - UPDATE 동작 (버전 검증)
- [ ] Vital 조회 - 시간 범위 필터링
- [ ] Vital 조회 - vital_type 필터링
- [ ] 위험도 스코어링 - 평균값 계산
- [ ] 위험도 스코어링 - Rule 평가
- [ ] 위험도 스코어링 - risk_level 결정

#### 보안 테스트

- [ ] 인증 헤더 없이 요청 시 401 반환
- [ ] 잘못된 토큰으로 요청 시 401 반환
- [ ] Swagger UI 접근 시 인증 불필요

#### 인프라 테스트

- [ ] Docker 빌드 성공
- [ ] docker-compose up 정상 동작
- [ ] PostgreSQL 연결 성공
- [ ] 환경 변수 적용 확인

#### 문서 확인

- [ ] Swagger UI 접근 가능
- [ ] 모든 API 명세 표시
- [ ] README 내용 정확성

---

## 산출물 체크리스트

| 파일 | 설명 | 상태 |
|------|------|------|
| Dockerfile | 멀티 스테이지 빌드 | [ ] |
| docker-compose.yml | 앱 + DB 구성 | [ ] |
| init.sql | DDL 스크립트 | [ ] |
| .env.example | 환경 변수 예시 | [ ] |
| README.md | 실행 방법 및 설계 설명 | [ ] |
| Swagger UI | API 문서 | [ ] |

---

## 완료 조건

- [ ] `docker-compose up` 한 번에 전체 시스템 실행
- [ ] Swagger UI에서 모든 API 테스트 가능
- [ ] README에 실행 방법 및 Optimistic Lock 설명 포함
- [ ] 전체 테스트 스위트 통과
- [ ] 환경 변수로 설정 분리 완료
