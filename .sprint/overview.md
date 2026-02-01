# AITRICS Vital Monitoring System - Sprint Overview

> BE Senior 채용 과제 구현을 위한 스프린트 계획서

---

## 프로젝트 목표

병원 환자의 Vital Signs(생체징후) 데이터를 관리하고, Rule 기반 위험도 스코어링을 제공하는 REST API 시스템 구현

---

## 기술 스택

| 항목 | 선정 기술 | 선정 이유 |
|------|-----------|-----------|
| Language | Kotlin 2.0 | Null Safety, 간결한 문법, JPA 호환성 |
| Framework | Spring Boot 3.2.x | 엔터프라이즈 표준, 풍부한 생태계 |
| ORM | Spring Data JPA | Optimistic Lock 네이티브 지원 |
| Database | PostgreSQL / H2 | Production / Test 환경 분리 |
| API Docs | SpringDoc OpenAPI 2.x | Swagger UI 자동 생성 |
| Test | JUnit 5, MockK, Kotest | Kotlin 친화적 테스트 프레임워크 |
| Container | Docker, docker-compose | 온프레미스 배포 대응 |

---

## 가상 팀 구성

| 역할 | 책임 | 담당 Phase |
|------|------|------------|
| **Architect** | 시스템 구조 설계, 데이터 정합성 전략 | Phase 1, 4, 5 |
| **Developer** | API 구현, 비즈니스 로직 코딩 | Phase 2, 3, 4, 5 |
| **QA** | 테스트 케이스 작성, 동시성 검증 | Phase 3, 4, 6 |
| **DevOps** | 환경 설정, Docker, 문서화 | Phase 1, 2, 6 |

---

## Phase 요약

| Phase | 제목 | 주요 산출물 |
|-------|------|-------------|
| 1 | Foundation & Schema Design | build.gradle.kts, DDD-lite 구조, ERD, DDL |
| 2 | Security & Auth Middleware | SecurityConfig, BearerTokenFilter |
| 3 | Patient Management API | Patient 엔티티, POST/PUT API, 409 테스트 |
| 4 | Vital Data & UPSERT Logic | Vital 엔티티(복합키), UPSERT API |
| 5 | Risk Inference Engine | RiskRule, InferenceController |
| 6 | Packaging & Final Docs | Dockerfile, Swagger, README |

---

## 핵심 구현 포인트

### 1. Optimistic Lock (낙관적 락)
```
적용 대상:
- PUT /api/v1/patients/{patient_id} - 환자 정보 수정
- POST /api/v1/vitals - Vital 데이터 UPDATE 시

동작 방식:
1. 클라이언트가 version 값을 포함하여 요청
2. DB의 현재 version과 비교
3. 일치 → 업데이트 수행 (version + 1)
4. 불일치 → 409 Conflict 반환
```

### 2. 복합 식별자 UPSERT
```
복합키: (patient_id, recorded_at, vital_type)

UPSERT 로직:
1. 복합키로 기존 데이터 조회
2. 존재하지 않음 → INSERT (version = 1)
3. 존재함 → version 검증 후 UPDATE
```

### 3. Result 패턴
```kotlin
sealed class Result<out T> {
    data class Success<T>(val data: T) : Result<T>()
    data class Failure(val error: DomainError) : Result<Nothing>()
}
```

---

## API 명세 요약

| Method | Endpoint | 설명 |
|--------|----------|------|
| POST | /api/v1/patients | 환자 등록 |
| PUT | /api/v1/patients/{id} | 환자 수정 (Optimistic Lock) |
| POST | /api/v1/vitals | Vital UPSERT (Optimistic Lock) |
| GET | /api/v1/patients/{id}/vitals | Vital 조회 |
| POST | /api/v1/inference/vital-risk | 위험도 스코어링 |

---

## 검증 체크리스트

- [ ] 모든 API에 Bearer Token 인증 적용
- [ ] 환자 수정 시 version 불일치 → 409 Conflict
- [ ] Vital UPDATE 시 version 불일치 → 409 Conflict
- [ ] 복합키 (patient_id, recorded_at, vital_type) 유일성 보장
- [ ] Rule 기반 스코어링 정확도 검증
- [ ] Docker 환경에서 정상 실행
- [ ] Swagger UI 접근 가능

---

## 폴더 구조 (DDD-lite)

```
src/main/kotlin/com/aitrics/vital/
├── api/                         # Interfaces Layer
│   ├── controller/              # REST 컨트롤러
│   ├── dto/                     # Request/Response DTO
│   └── exception/               # Global Exception Handler
├── application/                 # Use Cases Layer
│   └── service/                 # 비즈니스 프로세스 오케스트레이션
├── domain/                      # Core Logic Layer
│   ├── model/                   # 엔티티, 값 객체
│   ├── repository/              # 리포지토리 인터페이스
│   └── service/                 # 도메인 로직 (스코어링 규칙)
├── infrastructure/              # Tech Details Layer
│   ├── persistence/             # JPA Entity, Repository 구현체
│   ├── security/                # Bearer Token 인증
│   └── config/                  # 환경 설정
└── common/                      # 공용 유틸리티
```
