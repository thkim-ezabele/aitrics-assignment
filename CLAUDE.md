# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

Hospital patient vital signs (생체징후) management and rule-based risk scoring REST API built with Kotlin 2.0 and Spring Boot 3.2.5. Uses PostgreSQL 16 for production and H2 for testing.

## Build & Run Commands

```bash
# Run all tests
./gradlew test

# Run specific test class
./gradlew test --tests "PatientServiceTest"

# Run application (H2 in-memory)
./gradlew :app:bootRun

# Run with PostgreSQL
DATABASE_URL=jdbc:postgresql://localhost:5432/vital_db \
DATABASE_USER=postgres DATABASE_PASSWORD=postgres \
BEARER_TOKEN=your-token ./gradlew :app:bootRun

# Docker
docker-compose up -d              # Start services
docker-compose down -v            # Stop and reset data
docker-compose logs -f app        # View logs
```

## Architecture (DDD-lite Layered)

```
backend/app/src/main/kotlin/com/aitrics/vital/
├── api/              # REST layer (controllers, DTOs, exception handlers)
├── application/      # Use cases (service orchestration, transactions)
├── domain/           # Core logic (entities, repositories, domain services)
├── infrastructure/   # Tech details (JPA impl, security, config)
└── common/           # Shared utilities (Result pattern, exceptions)
```

**Dependency flow:** api → application → domain ← infrastructure

## Key Patterns

### Result Pattern for Error Handling
Services return `Result<T>` instead of throwing exceptions:
```kotlin
sealed class Result<out T> {
    data class Success<T>(val data: T) : Result<T>()
    data class Failure(val error: DomainError) : Result<Nothing>()
}
```

### Optimistic Locking
Patient and Vital entities use JPA `@Version`. When version mismatch occurs, return 409 Conflict. Clients must include `version` in update requests.

### Vital Composite Key
`Vital` uses `@EmbeddedId` with `VitalId(patientId, recordedAt, vitalType)` for database-level uniqueness.

### Risk Scoring Strategy
`RiskRule` interface implementations are auto-discovered via Spring. `RiskEvaluator` aggregates rules:
- 0 triggered → LOW
- 1-2 triggered → MEDIUM
- 3+ triggered → HIGH

## API Endpoints

All endpoints require `Authorization: Bearer <token>` header.

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/v1/patients` | Register patient |
| PUT | `/api/v1/patients/{id}` | Update patient (requires version) |
| GET | `/api/v1/patients/{id}` | Get patient |
| POST | `/api/v1/vitals` | UPSERT vital data |
| GET | `/api/v1/patients/{id}/vitals` | Query vitals (params: from, to, vital_type) |
| POST | `/api/v1/inference/vital-risk` | Calculate risk score |

Swagger UI: `http://localhost:8080/swagger-ui.html`

## Kotlin Conventions

- **Immutability first:** Use `val` by default, `var` only when necessary
- **No `!!` operator:** Use `?.`, `?:`, `checkNotNull()` instead
- **Data classes** for DTOs and command objects
- **Test naming:** Use Korean backtick style: `` `환자 정보 수정 시 버전이 다르면 409 에러를 반환한다` ``
- **Extension functions** for entity-to-DTO conversions

## Testing

- **Framework:** JUnit 5 with Kotest BehaviorSpec
- **Mocking:** MockK
- **Pattern:** Given-When-Then structure
- **Report:** `app/build/reports/tests/test/index.html`

## Environment Variables

| Variable | Description | Default |
|----------|-------------|---------|
| DATABASE_URL | DB connection URL | jdbc:h2:mem:testdb |
| DATABASE_USER | DB username | sa |
| DATABASE_PASSWORD | DB password | (empty) |
| BEARER_TOKEN | Auth token | (required) |
| VITAL_RISK_TIME_WINDOW_HOURS | Risk calculation window | 24 |
| SERVER_PORT | Server port | 8080 |

## Key Files

- Entry point: `VitalApplication.kt`
- Database schema: `backend/init.sql`
- Build config: `backend/app/build.gradle.kts`
- Docker setup: `backend/docker-compose.yml`
- Coding conventions: `.docs/conventions/kotlin-conventions.md`
