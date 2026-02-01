# Phase 1: Foundation & Schema Design

> **담당**: Architect, DevOps

---

## 목표

프로젝트 기반 구축 및 데이터베이스 스키마 설계

---

## 태스크 목록

### 1.1 프로젝트 초기화 (DevOps)

- [ ] build.gradle.kts 의존성 추가
  ```kotlin
  dependencies {
      // Spring Boot
      implementation("org.springframework.boot:spring-boot-starter-data-jpa")
      implementation("org.springframework.boot:spring-boot-starter-web")
      implementation("org.springframework.boot:spring-boot-starter-security")
      implementation("org.springframework.boot:spring-boot-starter-validation")

      // Kotlin
      implementation("com.fasterxml.jackson.module:jackson-module-kotlin")
      implementation("org.jetbrains.kotlin:kotlin-reflect")

      // API Docs
      implementation("org.springdoc:springdoc-openapi-starter-webmvc-ui:2.3.0")

      // Database
      runtimeOnly("org.postgresql:postgresql")
      runtimeOnly("com.h2database:h2")

      // Testing
      testImplementation("org.springframework.boot:spring-boot-starter-test")
      testImplementation("io.mockk:mockk:1.13.8")
      testImplementation("io.kotest:kotest-runner-junit5:5.8.0")
  }
  ```

- [ ] Kotlin JPA 플러그인 설정
  ```kotlin
  plugins {
      kotlin("plugin.spring")
      kotlin("plugin.jpa")
      kotlin("plugin.allopen")
  }

  allOpen {
      annotation("jakarta.persistence.Entity")
      annotation("jakarta.persistence.MappedSuperclass")
      annotation("jakarta.persistence.Embeddable")
  }
  ```

---

### 1.2 DDD-lite 폴더 구조 생성 (Architect)

```
app/src/main/kotlin/com/aitrics/vital/
├── api/
│   ├── controller/
│   ├── dto/
│   └── exception/
├── application/
│   └── service/
├── domain/
│   ├── model/
│   ├── repository/
│   └── service/
├── infrastructure/
│   ├── persistence/
│   ├── security/
│   └── config/
└── common/
```

---

### 1.3 DB 스키마 설계 (Architect)

#### ERD

```
┌─────────────────────────────────────┐
│              patients               │
├─────────────────────────────────────┤
│ patient_id   VARCHAR(20)  PK        │
│ name         VARCHAR(100) NOT NULL  │
│ gender       VARCHAR(1)   NOT NULL  │
│ birth_date   DATE         NOT NULL  │
│ version      BIGINT       NOT NULL  │
│ created_at   TIMESTAMP    NOT NULL  │
│ updated_at   TIMESTAMP    NOT NULL  │
└─────────────────────────────────────┘
                │
                │ 1:N
                ▼
┌─────────────────────────────────────┐
│               vitals                │
├─────────────────────────────────────┤
│ patient_id   VARCHAR(20)  PK, FK    │
│ recorded_at  TIMESTAMP    PK        │
│ vital_type   VARCHAR(10)  PK        │
│ value        DECIMAL(10,2) NOT NULL │
│ version      BIGINT       NOT NULL  │
│ created_at   TIMESTAMP    NOT NULL  │
│ updated_at   TIMESTAMP    NOT NULL  │
└─────────────────────────────────────┘
  (patient_id, recorded_at, vital_type) = 복합 PK
```

#### DDL

```sql
-- patients 테이블
CREATE TABLE patients (
    patient_id  VARCHAR(20) PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    gender      VARCHAR(1) NOT NULL CHECK (gender IN ('M', 'F')),
    birth_date  DATE NOT NULL,
    version     BIGINT NOT NULL DEFAULT 0,
    created_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- vitals 테이블
CREATE TABLE vitals (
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

-- 인덱스 (조회 성능 최적화)
CREATE INDEX idx_vitals_patient_time ON vitals(patient_id, recorded_at);
CREATE INDEX idx_vitals_patient_type_time ON vitals(patient_id, vital_type, recorded_at);
```

---

### 1.4 환경 설정 (DevOps)

#### .env.example

```env
# Database
DATABASE_URL=jdbc:postgresql://localhost:5432/vital_db
DATABASE_USER=postgres
DATABASE_PASSWORD=postgres

# Security
BEARER_TOKEN=your-secret-bearer-token

# Inference
VITAL_RISK_TIME_WINDOW_HOURS=24

# Server
SERVER_PORT=8080
```

#### application.yml

```yaml
spring:
  datasource:
    url: ${DATABASE_URL:jdbc:h2:mem:testdb}
    username: ${DATABASE_USER:sa}
    password: ${DATABASE_PASSWORD:}
    driver-class-name: ${DATABASE_DRIVER:org.h2.Driver}
  jpa:
    hibernate:
      ddl-auto: validate
    open-in-view: false
    properties:
      hibernate:
        format_sql: true
  h2:
    console:
      enabled: ${H2_CONSOLE_ENABLED:false}

server:
  port: ${SERVER_PORT:8080}

app:
  security:
    bearer-token: ${BEARER_TOKEN:}
  inference:
    time-window-hours: ${VITAL_RISK_TIME_WINDOW_HOURS:24}

springdoc:
  api-docs:
    path: /api-docs
  swagger-ui:
    path: /swagger-ui.html
```

---

## 완료 조건

- [ ] Gradle 빌드 성공
- [ ] DDD-lite 폴더 구조 생성 완료
- [ ] DDL 스크립트 작성 완료
- [ ] .env.example 작성 완료
- [ ] application.yml 환경 분리 완료

---

## 다음 Phase 연계

Phase 2에서 SecurityConfig를 구현하기 위해 `app.security.bearer-token` 설정이 필요합니다.
