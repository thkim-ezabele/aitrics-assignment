# Phase 4: Vital Data & UPSERT Logic

> **담당**: Architect, Developer

---

## 목표

Vital 데이터의 복합 식별자 기반 UPSERT 구현 및 Optimistic Lock 적용

---

## API 명세

| Method | Endpoint | 설명 | Optimistic Lock |
|--------|----------|------|-----------------|
| POST | /api/v1/vitals | Vital UPSERT | UPDATE 시 **필수** |
| GET | /api/v1/patients/{patient_id}/vitals | Vital 조회 | - |

---

## 핵심 설계: 복합 식별자 UPSERT

```
복합키: (patient_id, recorded_at, vital_type)

UPSERT 로직:
┌─────────────────────────────────────────────────────────┐
│  1. 복합키로 기존 데이터 조회                           │
│                                                         │
│  2. 존재하지 않음?                                      │
│     └─ INSERT (version = 1)                            │
│                                                         │
│  3. 존재함?                                             │
│     ├─ version 일치 → UPDATE (version + 1)             │
│     └─ version 불일치 → 409 Conflict                   │
└─────────────────────────────────────────────────────────┘
```

---

## 태스크 목록

### 4.1 Domain Layer (Architect)

#### VitalType Enum

**파일 위치**: `domain/model/VitalType.kt`

```kotlin
enum class VitalType {
    HR,    // 심박수
    RR,    // 호흡수
    SBP,   // 수축기 혈압
    DBP,   // 이완기 혈압
    SpO2,  // 산소포화도
    BT     // 체온
}
```

#### VitalId (복합 식별자)

**파일 위치**: `domain/model/VitalId.kt`

```kotlin
@Embeddable
data class VitalId(
    @Column(name = "patient_id", length = 20)
    val patientId: String,

    @Column(name = "recorded_at")
    val recordedAt: Instant,

    @Column(name = "vital_type", length = 10)
    @Enumerated(EnumType.STRING)
    val vitalType: VitalType
) : Serializable {
    companion object {
        private const val serialVersionUID = 1L
    }
}
```

#### Vital 엔티티

**파일 위치**: `domain/model/Vital.kt`

```kotlin
@Entity
@Table(name = "vitals")
class Vital(
    @EmbeddedId
    val id: VitalId,

    @Column(name = "value", nullable = false, precision = 10, scale = 2)
    var value: Double,

    @Version
    @Column(name = "version", nullable = false)
    val version: Long = 1,

    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = Instant.now(),

    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now()
) {
    fun update(newValue: Double) {
        this.value = newValue
        this.updatedAt = Instant.now()
    }
}
```

#### Repository 인터페이스

**파일 위치**: `domain/repository/VitalRepository.kt`

```kotlin
interface VitalRepository {
    fun findById(id: VitalId): Vital?
    fun save(vital: Vital): Vital
    fun findByPatientIdAndTimeRange(
        patientId: String,
        from: Instant,
        to: Instant,
        vitalType: VitalType? = null
    ): List<Vital>
}
```

---

### 4.2 Application Layer (Developer)

#### VitalService

**파일 위치**: `application/service/VitalService.kt`

```kotlin
@Service
@Transactional
class VitalService(
    private val vitalRepository: VitalRepository,
    private val patientRepository: PatientRepository
) {
    fun upsert(command: UpsertVitalCommand): Result<Vital> {
        // 환자 존재 여부 확인
        if (!patientRepository.existsById(command.patientId)) {
            return Result.Failure(DomainError.PatientNotFound)
        }

        val vitalId = VitalId(
            patientId = command.patientId,
            recordedAt = command.recordedAt,
            vitalType = command.vitalType
        )

        val existingVital = vitalRepository.findById(vitalId)

        return if (existingVital == null) {
            // INSERT: 새 데이터 저장 (version = 1)
            val newVital = Vital(
                id = vitalId,
                value = command.value,
                version = 1
            )
            Result.Success(vitalRepository.save(newVital))
        } else {
            // UPDATE: Optimistic Lock 검증
            if (existingVital.version != command.version) {
                return Result.Failure(DomainError.VersionMismatch)
            }

            existingVital.update(command.value)
            Result.Success(vitalRepository.save(existingVital))
        }
    }

    @Transactional(readOnly = true)
    fun findByPatientAndTimeRange(query: VitalQuery): Result<List<Vital>> {
        if (!patientRepository.existsById(query.patientId)) {
            return Result.Failure(DomainError.PatientNotFound)
        }

        val vitals = vitalRepository.findByPatientIdAndTimeRange(
            patientId = query.patientId,
            from = query.from,
            to = query.to,
            vitalType = query.vitalType
        )

        return Result.Success(vitals)
    }
}

// Commands & Queries
data class UpsertVitalCommand(
    val patientId: String,
    val recordedAt: Instant,
    val vitalType: VitalType,
    val value: Double,
    val version: Long
)

data class VitalQuery(
    val patientId: String,
    val from: Instant,
    val to: Instant,
    val vitalType: VitalType? = null
)
```

---

### 4.3 API Layer (Developer)

#### DTO

**파일 위치**: `api/dto/VitalDto.kt`

```kotlin
// Request
data class UpsertVitalRequest(
    @field:NotBlank
    @JsonProperty("patient_id")
    val patientId: String,

    @field:NotNull
    @JsonProperty("recorded_at")
    val recordedAt: Instant,

    @field:NotNull
    @JsonProperty("vital_type")
    val vitalType: VitalType,

    @field:NotNull
    val value: Double,

    @field:NotNull
    val version: Long
)

// Response
data class VitalResponse(
    @JsonProperty("patient_id")
    val patientId: String,
    @JsonProperty("vital_type")
    val vitalType: VitalType,
    val items: List<VitalItem>,
    val version: Long? = null
)

data class VitalItem(
    @JsonProperty("recorded_at")
    val recordedAt: Instant,
    val value: Double
)

data class UpsertVitalResponse(
    @JsonProperty("patient_id")
    val patientId: String,
    @JsonProperty("recorded_at")
    val recordedAt: Instant,
    @JsonProperty("vital_type")
    val vitalType: VitalType,
    val value: Double,
    val version: Long,
    val action: String  // "CREATED" or "UPDATED"
)
```

#### Controller

**파일 위치**: `api/controller/VitalController.kt`

```kotlin
@RestController
@RequestMapping("/api/v1")
class VitalController(
    private val vitalService: VitalService
) {
    @PostMapping("/vitals")
    fun upsert(@Valid @RequestBody request: UpsertVitalRequest): ResponseEntity<UpsertVitalResponse> {
        val command = UpsertVitalCommand(
            patientId = request.patientId,
            recordedAt = request.recordedAt,
            vitalType = request.vitalType,
            value = request.value,
            version = request.version
        )

        val isNew = request.version == 1L

        return when (val result = vitalService.upsert(command)) {
            is Result.Success -> {
                val status = if (isNew) HttpStatus.CREATED else HttpStatus.OK
                val action = if (isNew) "CREATED" else "UPDATED"

                ResponseEntity.status(status).body(
                    UpsertVitalResponse(
                        patientId = result.data.id.patientId,
                        recordedAt = result.data.id.recordedAt,
                        vitalType = result.data.id.vitalType,
                        value = result.data.value,
                        version = result.data.version,
                        action = action
                    )
                )
            }
            is Result.Failure -> throw result.error.toException()
        }
    }

    @GetMapping("/patients/{patientId}/vitals")
    fun findVitals(
        @PathVariable patientId: String,
        @RequestParam from: Instant,
        @RequestParam to: Instant,
        @RequestParam(name = "vital_type", required = false) vitalType: VitalType?
    ): ResponseEntity<List<VitalResponse>> {
        val query = VitalQuery(patientId, from, to, vitalType)

        return when (val result = vitalService.findByPatientAndTimeRange(query)) {
            is Result.Success -> {
                val grouped = result.data.groupBy { it.id.vitalType }
                val responses = grouped.map { (type, vitals) ->
                    VitalResponse(
                        patientId = patientId,
                        vitalType = type,
                        items = vitals.map { VitalItem(it.id.recordedAt, it.value) }
                    )
                }
                ResponseEntity.ok(responses)
            }
            is Result.Failure -> throw result.error.toException()
        }
    }
}
```

---

### 4.4 Infrastructure Layer (Developer)

**파일 위치**: `infrastructure/persistence/JpaVitalRepository.kt`

```kotlin
@Repository
class JpaVitalRepository(
    private val springDataRepository: SpringDataVitalRepository
) : VitalRepository {

    override fun findById(id: VitalId): Vital? =
        springDataRepository.findById(id).orElse(null)

    override fun save(vital: Vital): Vital =
        springDataRepository.save(vital)

    override fun findByPatientIdAndTimeRange(
        patientId: String,
        from: Instant,
        to: Instant,
        vitalType: VitalType?
    ): List<Vital> {
        return if (vitalType != null) {
            springDataRepository.findByIdPatientIdAndIdRecordedAtBetweenAndIdVitalType(
                patientId, from, to, vitalType
            )
        } else {
            springDataRepository.findByIdPatientIdAndIdRecordedAtBetween(
                patientId, from, to
            )
        }
    }
}

interface SpringDataVitalRepository : JpaRepository<Vital, VitalId> {
    fun findByIdPatientIdAndIdRecordedAtBetween(
        patientId: String,
        from: Instant,
        to: Instant
    ): List<Vital>

    fun findByIdPatientIdAndIdRecordedAtBetweenAndIdVitalType(
        patientId: String,
        from: Instant,
        to: Instant,
        vitalType: VitalType
    ): List<Vital>
}
```

---

## 테스트 케이스 (QA)

### 4.5 UPSERT 단위 테스트

```kotlin
class VitalServiceTest : BehaviorSpec({
    Given("등록된 환자가 존재할 때") {
        every { patientRepository.existsById("P001") } returns true

        When("새로운 Vital 데이터를 저장하면") {
            every { vitalRepository.findById(any()) } returns null
            every { vitalRepository.save(any()) } answers { firstArg() }

            val command = UpsertVitalCommand("P001", Instant.now(), VitalType.HR, 80.0, 1)
            val result = vitalService.upsert(command)

            Then("INSERT가 수행된다") {
                result.shouldBeInstanceOf<Result.Success<Vital>>()
                (result as Result.Success).data.version shouldBe 1
            }
        }

        When("기존 Vital 데이터를 올바른 버전으로 수정하면") {
            val existingVital = Vital(VitalId("P001", Instant.now(), VitalType.HR), 80.0, 1)
            every { vitalRepository.findById(any()) } returns existingVital
            every { vitalRepository.save(any()) } answers { firstArg() }

            val command = UpsertVitalCommand("P001", existingVital.id.recordedAt, VitalType.HR, 90.0, 1)
            val result = vitalService.upsert(command)

            Then("UPDATE가 수행된다") {
                result.shouldBeInstanceOf<Result.Success<Vital>>()
            }
        }

        When("기존 Vital 데이터를 잘못된 버전으로 수정하면") {
            val existingVital = Vital(VitalId("P001", Instant.now(), VitalType.HR), 80.0, 2)
            every { vitalRepository.findById(any()) } returns existingVital

            val command = UpsertVitalCommand("P001", existingVital.id.recordedAt, VitalType.HR, 90.0, 1)
            val result = vitalService.upsert(command)

            Then("버전 불일치 에러가 반환된다") {
                result.shouldBeInstanceOf<Result.Failure>()
                (result as Result.Failure).error shouldBe DomainError.VersionMismatch
            }
        }
    }
})
```

### 4.6 동시성 테스트

```kotlin
@SpringBootTest
class VitalConcurrencyTest {

    @Test
    fun `동일한 Vital 데이터에 대한 동시 업데이트 시 하나만 성공한다`() = runBlocking {
        // Given: Vital 데이터 등록
        val patientId = "P001"
        val recordedAt = Instant.now()
        vitalService.upsert(UpsertVitalCommand(patientId, recordedAt, VitalType.HR, 80.0, 1))

        // When: 동시에 2개의 업데이트 요청
        val results = (1..2).map {
            async {
                runCatching {
                    vitalService.upsert(
                        UpsertVitalCommand(patientId, recordedAt, VitalType.HR, 90.0 + it, 1)
                    )
                }
            }
        }.awaitAll()

        // Then: 하나는 성공, 하나는 실패
        val successes = results.count { it.isSuccess && it.getOrNull() is Result.Success }
        val failures = results.count { it.isFailure || it.getOrNull() is Result.Failure }

        successes shouldBe 1
        failures shouldBe 1
    }
}
```

---

## 완료 조건

- [ ] POST /api/v1/vitals UPSERT 정상 동작
- [ ] 복합키 (patient_id, recorded_at, vital_type) 유일성 보장
- [ ] INSERT 시 version = 1로 저장
- [ ] UPDATE 시 version 불일치 → 409 Conflict
- [ ] GET /api/v1/patients/{id}/vitals 조회 정상 동작
- [ ] 동시성 테스트 통과

---

## 다음 Phase 연계

Phase 5에서 Inference API는 이 Vital 데이터를 조회하여 평균값을 계산합니다.
