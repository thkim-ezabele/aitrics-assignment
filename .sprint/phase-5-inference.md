# Phase 5: Risk Inference Engine

> **담당**: Developer, Architect

---

## 목표

Rule 기반 위험도 스코어링 엔진 구현 (Strategy Pattern 적용)

---

## API 명세

| Method | Endpoint | 설명 |
|--------|----------|------|
| POST | /api/v1/inference/vital-risk | 환자 위험도 스코어링 |

---

## 스코어링 로직

### 위험 조건

| 조건 | 의미 |
|------|------|
| HR > 120 | 심박수 이상 |
| SBP < 90 | 저혈압 |
| SpO2 < 90 | 산소포화도 저하 |

### 위험 등급

| 충족 조건 수 | risk_level |
|--------------|------------|
| 0 | LOW |
| 1-2 | MEDIUM |
| ≥3 | HIGH |

### 처리 흐름

```
┌─────────────────────────────────────────────────────────┐
│  1. 환자 존재 여부 확인                                  │
│                                                         │
│  2. 최근 N시간(TIME_WINDOW) 내 Vital 데이터 조회        │
│                                                         │
│  3. Vital Type별 평균값 계산 (HR, SBP, SpO2)           │
│                                                         │
│  4. 각 Rule 평가 (Strategy Pattern)                    │
│     ├─ HighHeartRateRule: HR > 120                     │
│     ├─ LowBloodPressureRule: SBP < 90                  │
│     └─ LowOxygenSaturationRule: SpO2 < 90             │
│                                                         │
│  5. 충족된 Rule 수에 따라 risk_level 결정              │
│                                                         │
│  6. Response 구성                                       │
└─────────────────────────────────────────────────────────┘
```

---

## 태스크 목록

### 5.1 Domain Layer (Architect)

#### RiskLevel Enum

**파일 위치**: `domain/model/RiskLevel.kt`

```kotlin
enum class RiskLevel {
    LOW,
    MEDIUM,
    HIGH
}
```

#### RiskRule Interface (Strategy Pattern)

**파일 위치**: `domain/service/RiskRule.kt`

```kotlin
interface RiskRule {
    val description: String
    val targetVitalType: VitalType

    fun evaluate(average: Double?): Boolean
}

@Component
class HighHeartRateRule : RiskRule {
    override val description = "HR > 120"
    override val targetVitalType = VitalType.HR

    override fun evaluate(average: Double?): Boolean =
        average?.let { it > 120 } ?: false
}

@Component
class LowBloodPressureRule : RiskRule {
    override val description = "SBP < 90"
    override val targetVitalType = VitalType.SBP

    override fun evaluate(average: Double?): Boolean =
        average?.let { it < 90 } ?: false
}

@Component
class LowOxygenSaturationRule : RiskRule {
    override val description = "SpO2 < 90"
    override val targetVitalType = VitalType.SpO2

    override fun evaluate(average: Double?): Boolean =
        average?.let { it < 90 } ?: false
}
```

#### RiskAssessment Value Object

**파일 위치**: `domain/model/RiskAssessment.kt`

```kotlin
data class RiskAssessment(
    val patientId: String,
    val riskLevel: RiskLevel,
    val triggeredRules: List<String>,
    val vitalAverages: Map<VitalType, Double>,
    val dataPointsAnalyzed: Int,
    val timeRange: TimeRange,
    val evaluatedAt: Instant = Instant.now()
)

data class TimeRange(
    val from: Instant,
    val to: Instant
)
```

#### RiskEvaluator (Domain Service)

**파일 위치**: `domain/service/RiskEvaluator.kt`

```kotlin
@Component
class RiskEvaluator(
    private val rules: List<RiskRule>
) {
    fun evaluate(averages: Map<VitalType, Double>): RiskEvaluationResult {
        val triggeredRules = rules
            .filter { rule -> rule.evaluate(averages[rule.targetVitalType]) }
            .map { it.description }

        val riskLevel = when (triggeredRules.size) {
            0 -> RiskLevel.LOW
            in 1..2 -> RiskLevel.MEDIUM
            else -> RiskLevel.HIGH
        }

        return RiskEvaluationResult(riskLevel, triggeredRules)
    }
}

data class RiskEvaluationResult(
    val riskLevel: RiskLevel,
    val triggeredRules: List<String>
)
```

---

### 5.2 Application Layer (Developer)

#### InferenceService

**파일 위치**: `application/service/InferenceService.kt`

```kotlin
@Service
@Transactional(readOnly = true)
class InferenceService(
    private val vitalRepository: VitalRepository,
    private val patientRepository: PatientRepository,
    private val riskEvaluator: RiskEvaluator,
    private val appProperties: AppProperties
) {
    fun assessVitalRisk(command: AssessRiskCommand): Result<RiskAssessment> {
        // 1. 환자 존재 여부 확인
        if (!patientRepository.existsById(command.patientId)) {
            return Result.Failure(DomainError.PatientNotFound)
        }

        // 2. 시간 범위 계산
        val to = Instant.now()
        val from = to.minus(appProperties.inference.timeWindowHours.toLong(), ChronoUnit.HOURS)
        val timeRange = TimeRange(from, to)

        // 3. Vital 데이터 조회
        val vitals = vitalRepository.findByPatientIdAndTimeRange(
            patientId = command.patientId,
            from = from,
            to = to
        )

        // 4. Vital Type별 평균값 계산
        val averages = vitals.calculateAveragesByType()

        // 5. Rule 평가
        val evaluationResult = riskEvaluator.evaluate(averages)

        // 6. 결과 구성
        return Result.Success(
            RiskAssessment(
                patientId = command.patientId,
                riskLevel = evaluationResult.riskLevel,
                triggeredRules = evaluationResult.triggeredRules,
                vitalAverages = averages,
                dataPointsAnalyzed = vitals.size,
                timeRange = timeRange
            )
        )
    }
}

// Extension Function
fun List<Vital>.calculateAveragesByType(): Map<VitalType, Double> =
    this.groupBy { it.id.vitalType }
        .mapValues { (_, vitals) ->
            vitals.map { it.value }.average()
        }
        .filterValues { !it.isNaN() }

// Command
data class AssessRiskCommand(
    val patientId: String
)
```

---

### 5.3 API Layer (Developer)

#### DTO

**파일 위치**: `api/dto/InferenceDto.kt`

```kotlin
// Request
data class AssessRiskRequest(
    @field:NotBlank
    @JsonProperty("patient_id")
    val patientId: String
)

// Response
data class RiskAssessmentResponse(
    @JsonProperty("patient_id")
    val patientId: String,

    @JsonProperty("risk_level")
    val riskLevel: RiskLevel,

    @JsonProperty("triggered_rules")
    val triggeredRules: List<String>,

    @JsonProperty("vital_averages")
    val vitalAverages: Map<String, Double>,

    @JsonProperty("data_points_analyzed")
    val dataPointsAnalyzed: Int,

    @JsonProperty("time_range")
    val timeRange: TimeRangeResponse,

    @JsonProperty("evaluated_at")
    val evaluatedAt: Instant
)

data class TimeRangeResponse(
    val from: Instant,
    val to: Instant
)
```

#### Controller

**파일 위치**: `api/controller/InferenceController.kt`

```kotlin
@RestController
@RequestMapping("/api/v1/inference")
class InferenceController(
    private val inferenceService: InferenceService
) {
    @PostMapping("/vital-risk")
    fun assessVitalRisk(
        @Valid @RequestBody request: AssessRiskRequest
    ): ResponseEntity<RiskAssessmentResponse> {
        val command = AssessRiskCommand(request.patientId)

        return when (val result = inferenceService.assessVitalRisk(command)) {
            is Result.Success -> ResponseEntity.ok(result.data.toResponse())
            is Result.Failure -> throw result.error.toException()
        }
    }
}

// Extension
fun RiskAssessment.toResponse() = RiskAssessmentResponse(
    patientId = this.patientId,
    riskLevel = this.riskLevel,
    triggeredRules = this.triggeredRules,
    vitalAverages = this.vitalAverages.mapKeys { it.key.name },
    dataPointsAnalyzed = this.dataPointsAnalyzed,
    timeRange = TimeRangeResponse(this.timeRange.from, this.timeRange.to),
    evaluatedAt = this.evaluatedAt
)
```

---

## 테스트 케이스 (QA)

### 5.4 RiskEvaluator 단위 테스트

```kotlin
class RiskEvaluatorTest : BehaviorSpec({
    val rules = listOf(
        HighHeartRateRule(),
        LowBloodPressureRule(),
        LowOxygenSaturationRule()
    )
    val evaluator = RiskEvaluator(rules)

    Given("모든 Vital 값이 정상일 때") {
        val averages = mapOf(
            VitalType.HR to 80.0,
            VitalType.SBP to 120.0,
            VitalType.SpO2 to 98.0
        )

        When("위험도를 평가하면") {
            val result = evaluator.evaluate(averages)

            Then("LOW가 반환된다") {
                result.riskLevel shouldBe RiskLevel.LOW
                result.triggeredRules shouldBe emptyList()
            }
        }
    }

    Given("HR이 120을 초과할 때") {
        val averages = mapOf(
            VitalType.HR to 130.0,
            VitalType.SBP to 120.0,
            VitalType.SpO2 to 98.0
        )

        When("위험도를 평가하면") {
            val result = evaluator.evaluate(averages)

            Then("MEDIUM이 반환된다") {
                result.riskLevel shouldBe RiskLevel.MEDIUM
                result.triggeredRules shouldContain "HR > 120"
            }
        }
    }

    Given("모든 위험 조건이 충족될 때") {
        val averages = mapOf(
            VitalType.HR to 130.0,
            VitalType.SBP to 80.0,
            VitalType.SpO2 to 85.0
        )

        When("위험도를 평가하면") {
            val result = evaluator.evaluate(averages)

            Then("HIGH가 반환된다") {
                result.riskLevel shouldBe RiskLevel.HIGH
                result.triggeredRules.size shouldBe 3
            }
        }
    }

    Given("데이터가 없을 때") {
        val averages = emptyMap<VitalType, Double>()

        When("위험도를 평가하면") {
            val result = evaluator.evaluate(averages)

            Then("LOW가 반환된다 (조건 충족 불가)") {
                result.riskLevel shouldBe RiskLevel.LOW
            }
        }
    }
})
```

### 5.5 InferenceService 통합 테스트

```kotlin
@SpringBootTest
class InferenceServiceTest {

    @Test
    fun `24시간 내 Vital 데이터의 평균으로 위험도를 계산한다`() {
        // Given: 환자와 Vital 데이터 등록
        val patientId = "P001"
        patientRepository.save(Patient(patientId, "홍길동", "M", LocalDate.of(1990, 1, 1)))

        val now = Instant.now()
        listOf(
            Vital(VitalId(patientId, now.minusHours(1), VitalType.HR), 130.0),
            Vital(VitalId(patientId, now.minusHours(2), VitalType.HR), 125.0),
            Vital(VitalId(patientId, now.minusHours(1), VitalType.SBP), 85.0),
            Vital(VitalId(patientId, now.minusHours(1), VitalType.SpO2), 88.0)
        ).forEach { vitalRepository.save(it) }

        // When
        val result = inferenceService.assessVitalRisk(AssessRiskCommand(patientId))

        // Then
        result.shouldBeInstanceOf<Result.Success<RiskAssessment>>()
        val assessment = (result as Result.Success).data

        assessment.riskLevel shouldBe RiskLevel.HIGH
        assessment.triggeredRules.size shouldBe 3
        assessment.dataPointsAnalyzed shouldBe 4
        assessment.vitalAverages[VitalType.HR] shouldBe 127.5 // (130 + 125) / 2
    }
}
```

---

## 완료 조건

- [ ] POST /api/v1/inference/vital-risk 정상 동작
- [ ] 환경변수 `VITAL_RISK_TIME_WINDOW_HOURS` 적용
- [ ] 3가지 Rule (HR>120, SBP<90, SpO2<90) 동작
- [ ] 충족 조건 수에 따른 risk_level 정확도
- [ ] 평균값 계산 정확도
- [ ] Strategy Pattern 구조로 새 Rule 추가 용이
- [ ] 단위 테스트 통과
- [ ] 통합 테스트 통과

---

## 다음 Phase 연계

Phase 6에서 전체 API를 Swagger로 문서화하고 Docker로 패키징합니다.
