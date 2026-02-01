# AITRICS Vital Monitoring System

> 병원 환자 Vital Signs 데이터 관리 및 Rule 기반 위험도 스코어링 REST API

---

## 프로젝트 개요

AITRICS Backend Senior Engineer 채용 과제로, 의료 데이터 시스템의 핵심 기능인 **환자 관리**, **Vital 데이터 UPSERT**, **위험도 추론**을 구현한 REST API입니다.

### 주요 특징
- **Optimistic Locking**: 동시성 제어를 위한 버전 기반 낙관적 잠금
- **복합 키 UPSERT**: (patient_id, recorded_at, vital_type) 기반 데이터 관리
- **Rule 기반 추론**: Strategy Pattern을 활용한 확장 가능한 위험도 스코어링

---

## 기술 스택

| 항목 | 기술 |
|------|------|
| Language | Kotlin 2.0 |
| Framework | Spring Boot 3.2.x |
| Database | PostgreSQL 16 (Production) / H2 (Test) |
| API Docs | SpringDoc OpenAPI (Swagger UI) |
| Container | Docker, docker-compose |

---

## 빠른 시작

```bash
# 1. 환경 변수 설정
cd backend
cp .env.example .env
# 테스트용 토큰이 이미 설정되어 있어 바로 실행 가능

# 2. Docker로 실행
docker-compose up -d

# 3. API 문서 확인
# http://localhost:8080/swagger-ui.html
```

### 테스트용 인증 토큰
```
Authorization: Bearer test-token-12345
```

> 상세 실행 가이드는 [backend/README.md](./backend/README.md)를 참조하세요.

---

## 프로젝트 구조

```
aitrics/
├── backend/              # Vital API 소스코드
│   ├── app/              # Spring Boot 애플리케이션
│   ├── Dockerfile        # Docker 빌드 설정
│   ├── docker-compose.yml
│   ├── init.sql          # DB 스키마
│   └── README.md         # 상세 실행 가이드
│
├── .docs/                # 설계 문서
│   ├── requirement.md    # 요구사항 명세
│   ├── architecture.md   # 아키텍처 설계
│   └── conventions/      # 코딩 컨벤션
│
├── .sprint/              # 개발 스프린트 기록
│   ├── overview.md       # 전체 개요
│   └── phase-*.md        # 단계별 계획
│
├── .claude/              # Claude Code 에이전트 설정
│   └── agents/           # 서브에이전트 정의
│
├── AI_USAGE.md           # AI 도구 활용 기록
├── CLAUDE.md             # Claude Code 가이드
└── README.md             # 이 파일
```

---

## API 엔드포인트

| Method | Endpoint | 설명 |
|--------|----------|------|
| POST | `/api/v1/patients` | 환자 등록 |
| PUT | `/api/v1/patients/{id}` | 환자 수정 (Optimistic Lock) |
| GET | `/api/v1/patients/{id}` | 환자 조회 |
| POST | `/api/v1/vitals` | Vital UPSERT (Optimistic Lock) |
| GET | `/api/v1/patients/{id}/vitals` | Vital 조회 |
| POST | `/api/v1/inference/vital-risk` | 위험도 스코어링 |

> 모든 API는 Bearer Token 인증이 필요합니다.

---

## 핵심 구현 사항

### 1. Optimistic Locking (낙관적 잠금)
- **적용 대상**: PUT /patients/{id}, POST /vitals (UPDATE 시)
- **동작**: 요청의 version과 DB version 비교 → 불일치 시 409 Conflict
- **구현**: JPA `@Version` 어노테이션

### 2. 복합 키 UPSERT
- **복합 식별자**: (patient_id, recorded_at, vital_type)
- **동작**: 존재 여부 확인 → INSERT 또는 UPDATE

### 3. 위험도 스코어링 (Strategy Pattern)
- **규칙**: HR > 120, SBP < 90, SpO2 < 90
- **등급**: 0개 → LOW, 1-2개 → MEDIUM, 3개 이상 → HIGH

---

## 문서 링크

| 문서 | 설명 |
|------|------|
| [backend/README.md](./backend/README.md) | 상세 실행 가이드, 환경 변수, 트러블슈팅 |
| [.docs/requirement.md](./.docs/requirement.md) | 기능/비기능 요구사항 |
| [.docs/architecture.md](./.docs/architecture.md) | 시스템 아키텍처 설계 |
| [.docs/conventions/kotlin-conventions.md](./.docs/conventions/kotlin-conventions.md) | Kotlin 코딩 컨벤션 |
| [AI_USAGE.md](./AI_USAGE.md) | AI 도구 활용 기록 |

---

## 라이선스

Proprietary - AITRICS Inc.
