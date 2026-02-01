# AI_USAGE.md

> Claude Code (Claude Opus 4.5)를 활용한 AI 도구 사용 기록

---

## 1. 프로젝트 개요

- **프로젝트**: AITRICS Vital Monitoring System
- **설명**: 병원 환자 Vital Signs 데이터 관리 및 Rule 기반 위험도 스코어링 REST API
- **목적**: BE Senior 채용 과제 (3-6시간 분량)

---

## 2. AI 활용 워크플로우

### 2.1 전체 흐름

```
1. 서브에이전트 팀 구성 (.claude/agents/)
   ↓
2. 스프린트 계획 수립 (.sprint/)
   ↓
3. 스프린트별 담당 에이전트 자동 실행
   ↓
4. 스프린트 실행 명령 프롬프트 입력
   ↓
5. 결과물 생성
```

### 2.2 에이전트 팀 구성

| 에이전트 | 역할 | 담당 Phase |
|---------|------|-----------|
| **System Architect** | 스키마 설계, API 명세, ADR | Phase 1, 4, 5 |
| **Backend Developer** | API 구현, 비즈니스 로직, TDD | Phase 2, 3, 4, 5 |
| **Test Engineer QA** | 동시성 테스트, 경계 조건 검증 | Phase 3, 4, 6 |
| **DevOps Infra** | Docker, 환경 설정, 문서화 | Phase 1, 2, 6 |

### 2.3 실제 사용한 프롬프트 패턴

```
@.sprint/phase-{N}.md 해당 스프린트 실행해줘
```

스프린트 파일을 지정하면 담당 에이전트들이 자동으로 역할에 따라 구현 진행

---

## 3. 기술 스택 선정 이유

| 기술 | 선정 이유 |
|------|----------|
| **Kotlin 2.0** | Null Safety, 간결한 문법, JPA 호환성 |
| **Spring Boot 3.2.x** | 엔터프라이즈 표준, 풍부한 생태계 |
| **Spring Data JPA** | Optimistic Lock 네이티브 지원 (@Version) |
| **PostgreSQL / H2** | Production / Test 환경 분리 |
| **SpringDoc OpenAPI** | Swagger UI 자동 생성 |
| **Docker, docker-compose** | 온프레미스 배포 대응 |

---

## 4. 핵심 설계 결정사항 (채택 이유)

### 4.1 아키텍처: DDD-lite Layered Architecture

- **채택 이유**: 의료 데이터 복잡성을 도메인 모델로 명확화, 레이어별 테스트 용이
- **의존성 방향**: api → application → domain ← infrastructure

### 4.2 동시성 제어: Optimistic Locking (@Version)

- **채택 이유**: 읽기 위주 시스템에 적합, JPA 자동 관리, 409 Conflict로 명확한 피드백
- **적용 대상**: PUT /patients/{id}, POST /vitals (UPDATE 시)

### 4.3 복합 키: @EmbeddedId

- **구성**: patient_id + recorded_at + vital_type
- **채택 이유**: 비즈니스 의미 있는 조합, Type Safety, 중복 데이터 방지

### 4.4 예외 처리: Result 패턴 (sealed class)

- **채택 이유**: 명시적 성공/실패 표현, 컴파일 타임 검증, 테스트 용이

```kotlin
sealed class Result<out T> {
    data class Success<T>(val data: T) : Result<T>()
    data class Failure(val error: DomainError) : Result<Nothing>()
}
```

### 4.5 위험 스코어링: Strategy Pattern

- **채택 이유**: Open-Closed Principle, 새 규칙 추가 시 기존 코드 수정 불필요

---

## 5. Phase별 스프린트 실행 기록

### Phase 1: Foundation & Schema Design

| 항목 | 내용 |
|------|------|
| **실행** | `@.sprint/phase-1.md 해당 스프린트 실행해줘` |
| **담당** | System Architect, DevOps Infra |
| **산출물** | build.gradle.kts, init.sql, DDD-lite 폴더 구조, .env.example |
| **설계 결정** | @EmbeddedId 복합키 - Type Safety, 가독성 |

### Phase 2: Security & Auth

| 항목 | 내용 |
|------|------|
| **실행** | `@.sprint/phase-2.md 해당 스프린트 실행해줘` |
| **담당** | DevOps Infra, Backend Developer |
| **산출물** | SecurityConfig, BearerTokenFilter, GlobalExceptionHandler |
| **설계 결정** | Stateless 세션 + 고정 Bearer Token (요구사항 단순화) |

### Phase 3: Patient API

| 항목 | 내용 |
|------|------|
| **실행** | `@.sprint/phase-3.md 해당 스프린트 실행해줘` |
| **담당** | Backend Developer, Test Engineer QA |
| **산출물** | Patient 엔티티, PatientService, PatientController, 테스트 |
| **설계 결정** | @Version + 서비스 레이어 추가 검증 병행 |

### Phase 4: Vital UPSERT

| 항목 | 내용 |
|------|------|
| **실행** | `@.sprint/phase-4.md 해당 스프린트 실행해줘` |
| **담당** | System Architect, Backend Developer |
| **산출물** | VitalId, Vital 엔티티, VitalService, VitalController |
| **설계 결정** | 애플리케이션 UPSERT 로직 - DB 종속성 최소화 |

### Phase 5: Risk Inference

| 항목 | 내용 |
|------|------|
| **실행** | `@.sprint/phase-5.md 해당 스프린트 실행해줘` |
| **담당** | Backend Developer, System Architect |
| **산출물** | RiskRule 인터페이스, 3가지 규칙 구현체, RiskEvaluator, InferenceService |
| **설계 결정** | Strategy Pattern - Open-Closed Principle 준수 |

### Phase 6: Packaging

| 항목 | 내용 |
|------|------|
| **실행** | `@.sprint/phase-6.md 해당 스프린트 실행해줘` |
| **담당** | DevOps Infra, Test Engineer QA |
| **산출물** | Dockerfile, docker-compose.yml, OpenApiConfig, README.md |
| **설계 결정** | 멀티스테이지 빌드 + non-root 사용자 |

---

## 6. 미채택 대안 및 이유

| 대안 | 선택 | 미채택 이유 |
|------|------|-----------|
| Pessimistic Lock | **Optimistic Lock** | 읽기 위주 시스템, 성능 이슈 |
| @IdClass | **@EmbeddedId** | Type Safety, 가독성 |
| Throw/Try-Catch | **Result 패턴** | 명시성, 컴파일 타임 검증 |
| DB ON CONFLICT | **애플리케이션 UPSERT** | DB 종속성 최소화, 가독성 |
| JWT | **Bearer Token (고정)** | 요구사항 단순화, 온프레미스 환경 |

---

## 7. 의료 데이터 특수 고려사항

- **Audit Trail 필수**: createdAt, updatedAt 컬럼 필수 포함
- **Soft Delete 선호**: Hard Delete 지양 (데이터 보존)
- **법적 보유 요구사항**: 의료 데이터 보관 기간 고려

---

## 8. 참조 문서

| 폴더/파일 | 내용 |
|----------|------|
| `.claude/agents/` | 에이전트별 역할 정의 |
| `.docs/requirement.md` | 요구사항 명세 |
| `.docs/conventions/kotlin-conventions.md` | Kotlin 코딩 컨벤션 |
| `.sprint/overview.md` | 스프린트 전체 개요 |
| `.sprint/phase-*.md` | 각 Phase별 상세 계획 |
