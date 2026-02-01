# Kotlin 코딩 컨벤션

> 본 문서는 AITRICS Vital Monitoring System 프로젝트의 Kotlin 코딩 표준을 정의합니다.

---

## 1. 아키텍처 구조 (DDD-lite 기반 Layered Architecture)

단순한 CRUD를 넘어 확장성과 테스트 가능성을 고려한 구조입니다.

```
src/main/kotlin/com/aitrics/vital/
├── api/                         # Interfaces Layer
│   ├── controller/              # REST 컨트롤러 (인증 및 DTO 매핑)
│   ├── dto/                     # Request/Response 객체 (Web Layer 전용)
│   └── exception/               # Global Exception Handler
├── application/                 # Use Cases Layer
│   ├── service/                 # 비즈니스 프로세스 오케스트레이션
│   └── port/                    # (선택) 외부 시스템과의 통신 인터페이스
├── domain/                      # Core Logic Layer
│   ├── model/                   # 엔티티 및 값 객체 (Rich Domain Model)
│   ├── repository/              # 리포지토리 인터페이스
│   └── service/                 # 도메인 주도 로직 (예: 위험도 스코어링 규칙)
├── infrastructure/              # Tech Details Layer
│   ├── persistence/             # JPA Entity, Spring Data Repository 구현체
│   ├── security/                # Bearer Token 인증 처리 (Spring Security)
│   └── config/                  # 환경 변수 및 외부 설정
└── common/                      # 공용 유틸리티 및 상수
```

### 레이어별 책임

| 레이어         | 책임                                              | 의존 방향        |
|----------------|---------------------------------------------------|------------------|
| api            | HTTP 요청/응답 처리, DTO 변환                     | → application    |
| application    | 유스케이스 조합, 트랜잭션 관리                    | → domain         |
| domain         | 핵심 비즈니스 로직, 도메인 규칙                   | 독립적           |
| infrastructure | 기술 구현 (DB, 외부 API, 보안)                    | → domain         |

---

## 2. 코딩 컨벤션 (Kotlin Idiomatic Style)

### 2.1 기본 원칙

| 원칙              | 설명                                                                |
|-------------------|---------------------------------------------------------------------|
| Immutability First| 모든 변수는 기본적으로 `val`을 사용하며, 필요한 경우에만 `var` 허용 |
| Data Classes      | 상태를 가지는 객체(DTO, Command)는 `data class` 사용                |
| Null Safety       | `!!` 연산자 사용 엄격히 금지, `?.`, `?:`, `checkNotNull` 등 활용    |

### 2.2 명명 규칙 (Naming)

| 대상              | 규칙                    | 예시                                              |
|-------------------|-------------------------|---------------------------------------------------|
| Classes/Interfaces| PascalCase              | `PatientService`, `VitalRepository`               |
| Functions/Variables| camelCase              | `calculateRiskScore`, `patientId`                 |
| Enums/Constants   | SCREAMING_SNAKE_CASE    | `VITAL_TYPE_HR`, `MAX_RETRY_COUNT`                |
| Test Functions    | 백틱 문장형             | `` `환자 정보 수정 시 버전이 다르면 409 에러를 반환한다` `` |

### 2.3 패키지 구조

```kotlin
// 패키지명은 소문자, 언더스코어 없이 작성
package com.aitrics.vital.domain.model

// import 순서: kotlin stdlib → java stdlib → 외부 라이브러리 → 프로젝트 내부
import kotlin.collections.List
import java.time.Instant
import org.springframework.stereotype.Service
import com.aitrics.vital.domain.repository.PatientRepository
```

---

## 3. JPA & Entity 전략

### 3.1 Optimistic Lock 적용

엔티티 내에 `@Version` 필드를 반드시 포함합니다.

```kotlin
@Entity
@Table(name = "patients")
class Patient(
    @Id
    val patientId: String,

    var name: String,
    var gender: String,
    var birthDate: LocalDate,

    @Version
    val version: Long = 0
)
```

### 3.2 Kotlin JPA 플러그인 설정

Kotlin의 기본 특성(final)과 JPA의 프록시 생성을 위해 플러그인을 활성화합니다.

```kotlin
// build.gradle.kts
plugins {
    kotlin("plugin.jpa") version "1.9.0"
    kotlin("plugin.allopen") version "1.9.0"
}

allOpen {
    annotation("jakarta.persistence.Entity")
    annotation("jakarta.persistence.MappedSuperclass")
    annotation("jakarta.persistence.Embeddable")
}
```

### 3.3 복합 키 정의 (Composite Key)

Vital 데이터의 복합 식별자는 `@Embeddable`을 사용하여 명확히 정의합니다.

```kotlin
@Embeddable
data class VitalId(
    val patientId: String,
    val recordedAt: Instant,

    @Enumerated(EnumType.STRING)
    val vitalType: VitalType
) : Serializable

@Entity
@Table(name = "vitals")
class Vital(
    @EmbeddedId
    val id: VitalId,

    var value: Double,

    @Version
    val version: Long = 0
)
```

---

## 4. 시니어급 코드 품질 포인트

### 4.1 Result 패턴을 통한 예외 처리

비즈니스 로직에서 `throw`를 남발하기보다, 결과의 성공/실패를 명시적으로 반환합니다.

```kotlin
sealed class Result<out T> {
    data class Success<T>(val data: T) : Result<T>()
    data class Failure(val error: DomainError) : Result<Nothing>()
}

// 사용 예시
fun updatePatient(command: UpdatePatientCommand): Result<Patient> {
    val patient = patientRepository.findById(command.patientId)
        ?: return Result.Failure(DomainError.PatientNotFound)

    if (patient.version != command.version) {
        return Result.Failure(DomainError.VersionMismatch)
    }

    return Result.Success(patient.apply { /* update logic */ })
}
```

### 4.2 가독성 높은 비즈니스 규칙 (Strategy Pattern)

위험 스코어링 로직은 Strategy Pattern을 적용하여, 새로운 규칙이 추가되어도 기존 코드를 수정하지 않도록 설계합니다.

```kotlin
interface RiskRule {
    val description: String
    fun evaluate(averages: Map<VitalType, Double>): Boolean
}

class HighHeartRateRule : RiskRule {
    override val description = "HR > 120"
    override fun evaluate(averages: Map<VitalType, Double>): Boolean =
        averages[VitalType.HR]?.let { it > 120 } ?: false
}

class LowBloodPressureRule : RiskRule {
    override val description = "SBP < 90"
    override fun evaluate(averages: Map<VitalType, Double>): Boolean =
        averages[VitalType.SBP]?.let { it < 90 } ?: false
}

// Open-Closed Principle: 새 규칙 추가 시 기존 코드 수정 없이 확장 가능
@Component
class RiskEvaluator(private val rules: List<RiskRule>) {
    fun evaluate(averages: Map<VitalType, Double>): RiskAssessment {
        val triggeredRules = rules.filter { it.evaluate(averages) }
        val riskLevel = when (triggeredRules.size) {
            0 -> RiskLevel.LOW
            in 1..2 -> RiskLevel.MEDIUM
            else -> RiskLevel.HIGH
        }
        return RiskAssessment(riskLevel, triggeredRules.map { it.description })
    }
}
```

### 4.3 Extension Functions 활용

```kotlin
// 도메인 모델 확장
fun Patient.toResponse(): PatientResponse = PatientResponse(
    patientId = this.patientId,
    name = this.name,
    gender = this.gender,
    birthDate = this.birthDate,
    version = this.version
)

// 컬렉션 확장
fun List<Vital>.averageByType(): Map<VitalType, Double> =
    this.groupBy { it.id.vitalType }
        .mapValues { (_, vitals) -> vitals.map { it.value }.average() }
```

---

## 5. 테스트 전략

### 5.1 테스트 라이브러리

| 라이브러리 | 용도                                    |
|------------|-----------------------------------------|
| MockK      | Kotlin에 최적화된 모킹 라이브러리       |
| Kotest     | 서술적인 테스트 작성 (BehaviorSpec)     |
| Testcontainers | 통합 테스트용 DB 컨테이너            |

### 5.2 테스트 코드 예시

```kotlin
class PatientServiceTest : BehaviorSpec({
    val patientRepository = mockk<PatientRepository>()
    val patientService = PatientService(patientRepository)

    Given("환자가 존재하고") {
        val patient = Patient("P001", "홍길동", "M", LocalDate.of(1990, 1, 1), version = 1)
        every { patientRepository.findById("P001") } returns patient

        When("올바른 버전으로 수정 요청 시") {
            val command = UpdatePatientCommand("P001", "김철수", "M", LocalDate.of(1990, 1, 1), version = 1)
            val result = patientService.update(command)

            Then("수정이 성공한다") {
                result.shouldBeInstanceOf<Result.Success<Patient>>()
            }
        }

        When("잘못된 버전으로 수정 요청 시") {
            val command = UpdatePatientCommand("P001", "김철수", "M", LocalDate.of(1990, 1, 1), version = 99)
            val result = patientService.update(command)

            Then("버전 불일치 에러가 반환된다") {
                result.shouldBeInstanceOf<Result.Failure>()
                (result as Result.Failure).error shouldBe DomainError.VersionMismatch
            }
        }
    }
})
```

### 5.3 테스트 명명 규칙

```kotlin
// 한글 백틱 스타일 (권장)
@Test
fun `환자 정보 수정 시 버전이 다르면 409 에러를 반환한다`() { }

// Given-When-Then 주석
@Test
fun updatePatient_withMismatchedVersion_returns409() {
    // Given: 환자가 version=1로 존재
    // When: version=2로 수정 요청
    // Then: 409 Conflict 반환
}
```

---

## 6. 프로젝트 설정

### 6.1 build.gradle.kts 주요 의존성

```kotlin
plugins {
    kotlin("jvm") version "1.9.0"
    kotlin("plugin.spring") version "1.9.0"
    kotlin("plugin.jpa") version "1.9.0"
    id("org.springframework.boot") version "3.2.0"
}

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
    runtimeOnly("com.h2database:h2") // 테스트용

    // Testing
    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("io.mockk:mockk:1.13.8")
    testImplementation("io.kotest:kotest-runner-junit5:5.8.0")
    testImplementation("io.kotest:kotest-assertions-core:5.8.0")
    testImplementation("io.kotest.extensions:kotest-extensions-spring:1.1.3")
}

allOpen {
    annotation("jakarta.persistence.Entity")
    annotation("jakarta.persistence.MappedSuperclass")
    annotation("jakarta.persistence.Embeddable")
}
```

### 6.2 application.yml 환경 설정

```yaml
spring:
  datasource:
    url: ${DATABASE_URL:jdbc:h2:mem:testdb}
    username: ${DATABASE_USER:sa}
    password: ${DATABASE_PASSWORD:}
  jpa:
    hibernate:
      ddl-auto: validate
    open-in-view: false

app:
  security:
    bearer-token: ${BEARER_TOKEN:}
  inference:
    time-window-hours: ${VITAL_RISK_TIME_WINDOW_HOURS:24}
```

---

## 7. 코드 리뷰 체크리스트

- [ ] `!!` 연산자가 사용되지 않았는가?
- [ ] `var` 대신 `val`을 사용할 수 있는 곳은 없는가?
- [ ] 비즈니스 로직이 Domain Layer에 위치하는가?
- [ ] `@Version` 필드가 낙관적 락 대상 엔티티에 포함되어 있는가?
- [ ] 예외 대신 Result 패턴을 사용했는가?
- [ ] 테스트 코드가 Given-When-Then 구조를 따르는가?
- [ ] DTO와 Domain Model이 분리되어 있는가?
