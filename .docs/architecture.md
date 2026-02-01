# Advanced 인프라 아키텍처 설계서

> AITRICS Vital Monitoring System의 고도화된 인프라 설계 (MSA/Modular Monolith 관점)

---

## 1. 시스템 개요

### 1.1 설계 목표
- **확장성 (Scalability)**: 서비스 단위 독립 배포 및 스케일링
- **데이터 격리 (Isolation)**: 스키마 분리를 통한 도메인별 데이터 관리
- **보안 (Security)**: JWT 기반 Stateless 인증 + Redis 세션 관리

### 1.2 구현 상태

| 컴포넌트 | 상태 | 기술 스택 | 비고 |
|---------|:----:|----------|------|
| Auth API | 🔲 | Spring Boot, JWT | 설계 완료 |
| Vital API | ✅ | Spring Boot 3.2.x, Kotlin 2.0 | **구현됨** |
| Redis | 🔲 | Redis 7.x | 설계 완료 |
| PostgreSQL (vital) | ✅ | PostgreSQL 16 | **구현됨** |
| PostgreSQL (auth) | 🔲 | PostgreSQL 16 | 설계 완료 |
| API Gateway | 🔲 | Nginx/Kong | 설계 완료 |

---

## 2. 시스템 아키텍처

### 2.1 전체 구조

```mermaid
flowchart TB
    subgraph Client["Client Layer"]
        WEB[Web App]
        MOB[Mobile App]
    end

    subgraph Gateway["API Gateway"]
        IG[Ingress Controller<br/>Load Balancer]
    end

    subgraph Services["Service Layer"]
        AUTH[Auth API<br/>인증/인가]
        VITAL[Vital API<br/>비즈니스 로직]
    end

    subgraph Cache["Cache Layer"]
        REDIS[(Redis<br/>Session Store)]
    end

    subgraph Database["Database Layer"]
        PG[(PostgreSQL<br/>Multi-Schema)]
    end

    WEB --> IG
    MOB --> IG
    IG --> AUTH
    IG --> VITAL
    AUTH --> REDIS
    AUTH --> PG
    VITAL --> PG

    style VITAL fill:#90EE90
    style PG fill:#90EE90
```

> **범례**: 🟢 초록색 = 구현됨, 기본색 = 미구현 (설계만)

### 2.2 컴포넌트별 상세

#### Auth API (🔲 미구현)
```
역할: 사용자 인증 및 권한 부여
├── POST /auth/login     - 로그인, JWT 발행
├── POST /auth/refresh   - Access Token 재발급
├── POST /auth/logout    - 로그아웃, Refresh Token 무효화
└── GET  /auth/me        - 현재 사용자 정보
```

#### Vital API (✅ 구현됨)
```
역할: 환자 관리, Vital 데이터, 위험도 추론
├── POST /api/v1/patients              - 환자 등록
├── PUT  /api/v1/patients/{id}         - 환자 수정 (Optimistic Lock)
├── GET  /api/v1/patients/{id}         - 환자 조회
├── POST /api/v1/vitals                - Vital UPSERT (Optimistic Lock)
├── GET  /api/v1/patients/{id}/vitals  - Vital 조회
└── POST /api/v1/inference/vital-risk  - 위험도 스코어링
```

---

## 3. 인증 아키텍처 (JWT + Redis)

### 3.1 토큰 전략

| 토큰 유형 | 저장 위치 | 유효 기간 | 용도 |
|----------|----------|----------|------|
| Access Token | 클라이언트 (Memory) | 15분 | API 요청 인증 |
| Refresh Token | Redis | 7일 | Access Token 재발급 |

### 3.2 인증 워크플로우

```mermaid
sequenceDiagram
    autonumber
    participant C as Client
    participant G as API Gateway
    participant A as Auth API
    participant V as Vital API
    participant R as Redis
    participant DB as PostgreSQL

    rect rgb(230, 245, 255)
        Note over C,DB: 로그인 플로우
        C->>G: POST /auth/login
        G->>A: 요청 전달
        A->>DB: 사용자 검증 (auth.users)
        A->>A: JWT 생성 (Access + Refresh)
        A->>R: Refresh Token 저장 (TTL: 7d)
        A-->>C: { accessToken, refreshToken }
    end

    rect rgb(255, 245, 230)
        Note over C,DB: API 요청 플로우
        C->>G: GET /api/v1/patients (Authorization: Bearer {accessToken})
        G->>V: 요청 전달
        V->>V: JWT 서명 검증 (Stateless)
        V->>DB: 데이터 조회 (vital.patients)
        V-->>C: 응답 데이터
    end

    rect rgb(255, 230, 230)
        Note over C,DB: 토큰 재발급 플로우
        C->>G: POST /auth/refresh (refreshToken)
        G->>A: 요청 전달
        A->>R: Refresh Token 검증
        A->>A: 새 Access Token 생성
        A-->>C: { accessToken }
    end
```

### 3.3 JWT Claim 구조

```json
{
  "sub": "user-uuid",
  "iat": 1704067200,
  "exp": 1704068100,
  "roles": ["DOCTOR", "ADMIN"],
  "permissions": ["patient:read", "patient:write", "vital:read"]
}
```

---

## 4. 데이터베이스 설계

### 4.1 스키마 분리 전략

```mermaid
erDiagram
    %% Auth Schema
    users ||--o{ user_roles : has
    roles ||--o{ user_roles : has
    roles ||--o{ role_permissions : has
    permissions ||--o{ role_permissions : has

    %% Vital Schema
    patients ||--o{ vitals : has

    users {
        uuid id PK
        string username UK
        string password_hash
        timestamp created_at
    }

    roles {
        uuid id PK
        string name UK
        string description
    }

    user_roles {
        uuid user_id FK
        uuid role_id FK
    }

    permissions {
        uuid id PK
        string resource
        string action
    }

    role_permissions {
        uuid role_id FK
        uuid permission_id FK
    }

    patients {
        string patient_id PK
        string name
        string gender
        date birth_date
        bigint version
        timestamp created_at
        timestamp updated_at
    }

    vitals {
        string patient_id PK_FK
        timestamp recorded_at PK
        string vital_type PK
        decimal value
        bigint version
        timestamp created_at
        timestamp updated_at
    }
```

### 4.2 스키마별 상세

#### [Schema: auth] (🔲 미구현)

```sql
-- 사용자 테이블
CREATE TABLE auth.users (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    username    VARCHAR(50) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 역할 테이블
CREATE TABLE auth.roles (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name        VARCHAR(50) UNIQUE NOT NULL,
    description TEXT
);

-- 권한 테이블
CREATE TABLE auth.permissions (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    resource    VARCHAR(50) NOT NULL,
    action      VARCHAR(20) NOT NULL,
    UNIQUE(resource, action)
);
```

#### [Schema: vital] (✅ 구현됨)

```sql
-- 환자 테이블
CREATE TABLE vital.patients (
    patient_id  VARCHAR(20) PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    gender      VARCHAR(1) NOT NULL CHECK (gender IN ('M', 'F')),
    birth_date  DATE NOT NULL,
    version     BIGINT NOT NULL DEFAULT 0,
    created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 활력징후 테이블
CREATE TABLE vital.vitals (
    patient_id   VARCHAR(20) NOT NULL,
    recorded_at  TIMESTAMP NOT NULL,
    vital_type   VARCHAR(10) NOT NULL CHECK (vital_type IN ('HR','RR','SBP','DBP','SpO2','BT')),
    value        DECIMAL(10,2) NOT NULL,
    version      BIGINT NOT NULL DEFAULT 1,
    created_at   TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at   TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (patient_id, recorded_at, vital_type),
    FOREIGN KEY (patient_id) REFERENCES vital.patients(patient_id)
);

-- 인덱스
CREATE INDEX idx_vitals_patient_time ON vital.vitals(patient_id, recorded_at DESC);
CREATE INDEX idx_vitals_patient_type_time ON vital.vitals(patient_id, vital_type, recorded_at DESC);
```

---

## 5. 인프라 구성

### 5.1 Docker Compose 구조

```yaml
services:
  # API Gateway (미구현)
  gateway:
    image: nginx:alpine
    ports:
      - "80:80"
    depends_on:
      - auth-api
      - vital-api

  # Auth API (미구현)
  auth-api:
    build: ./auth-api
    environment:
      - DATABASE_URL=jdbc:postgresql://db:5432/aitrics?currentSchema=auth
      - REDIS_URL=redis://redis:6379
      - JWT_SECRET=${JWT_SECRET}
    depends_on:
      - db
      - redis

  # Vital API (구현됨)
  vital-api:
    build: ./backend
    ports:
      - "8080:8080"
    environment:
      - DATABASE_URL=jdbc:postgresql://db:5432/vital_db
      - BEARER_TOKEN=${BEARER_TOKEN}
    depends_on:
      - db

  # Redis (미구현)
  redis:
    image: redis:7-alpine
    ports:
      - "6379:6379"

  # PostgreSQL (구현됨)
  db:
    image: postgres:16-alpine
    environment:
      - POSTGRES_DB=vital_db
      - POSTGRES_USER=${DATABASE_USER}
      - POSTGRES_PASSWORD=${DATABASE_PASSWORD}
    volumes:
      - postgres_data:/var/lib/postgresql/data
      - ./init.sql:/docker-entrypoint-initdb.d/init.sql
```

### 5.2 환경 변수

| 변수명 | 설명 | 기본값 | 상태 |
|--------|------|--------|:----:|
| `DATABASE_URL` | PostgreSQL 연결 URL | - | ✅ |
| `DATABASE_USER` | DB 사용자 | postgres | ✅ |
| `DATABASE_PASSWORD` | DB 비밀번호 | - | ✅ |
| `BEARER_TOKEN` | API 인증 토큰 | - | ✅ |
| `JWT_SECRET` | JWT 서명 키 | - | 🔲 |
| `REDIS_URL` | Redis 연결 URL | - | 🔲 |
| `ACCESS_TOKEN_TTL` | Access Token 유효 시간 | 15m | 🔲 |
| `REFRESH_TOKEN_TTL` | Refresh Token 유효 시간 | 7d | 🔲 |

---

## 6. 확장 로드맵

### Phase 1: 현재 (✅ 완료)
- Vital API 구현
- PostgreSQL vital 스키마 구현
- Bearer Token 기반 인증

### Phase 2: 인증 고도화 (🔲 계획)
- Auth API 구현
- JWT 기반 인증 전환
- Redis Refresh Token 저장소

### Phase 3: 인프라 고도화 (🔲 계획)
- API Gateway 도입
- PostgreSQL auth 스키마 구현
- 서비스 간 통신 최적화

### Phase 4: 운영 고도화 (🔲 계획)
- Kubernetes 배포
- 모니터링/로깅 (Prometheus, Grafana, ELK)
- CI/CD 파이프라인

---

## 7. 참조 문서

| 문서 | 설명 |
|------|------|
| [requirement.md](./requirement.md) | 기능 요구사항 |
| [kotlin-conventions.md](./conventions/kotlin-conventions.md) | Kotlin 코딩 컨벤션 |
| [backend/README.md](../backend/README.md) | Vital API 실행 가이드 |
