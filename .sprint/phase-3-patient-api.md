# Phase 3: Patient Management API

> **담당**: Developer, QA

---

## 목표

환자 등록/수정 API 구현 및 Optimistic Lock을 통한 동시성 제어

---

## API 명세

| Method | Endpoint | 설명 | Optimistic Lock |
|--------|----------|------|-----------------|
| POST | /api/v1/patients | 환자 등록 | - |
| PUT | /api/v1/patients/{patient_id} | 환자 수정 | **필수** |

---

## 태스크 목록

### 3.1 Domain Layer (Developer)

#### Patient 엔티티

**파일 위치**: `domain/model/Patient.kt`

```kotlin
@Entity
@Table(name = "patients")
class Patient(
    @Id
    @Column(name = "patient_id", length = 20)
    val patientId: String,

    @Column(name = "name", length = 100, nullable = false)
    var name: String,

    @Column(name = "gender", length = 1, nullable = false)
    var gender: String,

    @Column(name = "birth_date", nullable = false)
    var birthDate: LocalDate,

    @Version
    @Column(name = "version", nullable = false)
    val version: Long = 0,

    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = Instant.now(),

    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now()
) {
    fun update(name: String, gender: String, birthDate: LocalDate) {
        this.name = name
        this.gender = gender
        this.birthDate = birthDate
        this.updatedAt = Instant.now()
    }
}
```

#### Repository 인터페이스

**파일 위치**: `domain/repository/PatientRepository.kt`

```kotlin
interface PatientRepository {
    fun findById(patientId: String): Patient?
    fun save(patient: Patient): Patient
    fun existsById(patientId: String): Boolean
}
```

---

### 3.2 Application Layer (Developer)

#### PatientService

**파일 위치**: `application/service/PatientService.kt`

```kotlin
@Service
@Transactional
class PatientService(
    private val patientRepository: PatientRepository
) {
    fun register(command: RegisterPatientCommand): Result<Patient> {
        if (patientRepository.existsById(command.patientId)) {
            return Result.Failure(DomainError.PatientAlreadyExists)
        }

        val patient = Patient(
            patientId = command.patientId,
            name = command.name,
            gender = command.gender,
            birthDate = command.birthDate
        )

        return Result.Success(patientRepository.save(patient))
    }

    fun update(command: UpdatePatientCommand): Result<Patient> {
        val patient = patientRepository.findById(command.patientId)
            ?: return Result.Failure(DomainError.PatientNotFound)

        // Optimistic Lock 검증
        if (patient.version != command.version) {
            return Result.Failure(DomainError.VersionMismatch)
        }

        patient.update(
            name = command.name,
            gender = command.gender,
            birthDate = command.birthDate
        )

        return Result.Success(patientRepository.save(patient))
    }
}

// Commands
data class RegisterPatientCommand(
    val patientId: String,
    val name: String,
    val gender: String,
    val birthDate: LocalDate
)

data class UpdatePatientCommand(
    val patientId: String,
    val name: String,
    val gender: String,
    val birthDate: LocalDate,
    val version: Long
)
```

---

### 3.3 API Layer (Developer)

#### DTO

**파일 위치**: `api/dto/PatientDto.kt`

```kotlin
// Request
data class RegisterPatientRequest(
    @field:NotBlank
    @JsonProperty("patient_id")
    val patientId: String,

    @field:NotBlank
    val name: String,

    @field:Pattern(regexp = "^[MF]$")
    val gender: String,

    @JsonProperty("birth_date")
    val birthDate: LocalDate
)

data class UpdatePatientRequest(
    @field:NotBlank
    val name: String,

    @field:Pattern(regexp = "^[MF]$")
    val gender: String,

    @JsonProperty("birth_date")
    val birthDate: LocalDate,

    @field:NotNull
    val version: Long
)

// Response
data class PatientResponse(
    @JsonProperty("patient_id")
    val patientId: String,
    val name: String,
    val gender: String,
    @JsonProperty("birth_date")
    val birthDate: LocalDate,
    val version: Long
)
```

#### Controller

**파일 위치**: `api/controller/PatientController.kt`

```kotlin
@RestController
@RequestMapping("/api/v1/patients")
class PatientController(
    private val patientService: PatientService
) {
    @PostMapping
    fun register(@Valid @RequestBody request: RegisterPatientRequest): ResponseEntity<PatientResponse> {
        val command = RegisterPatientCommand(
            patientId = request.patientId,
            name = request.name,
            gender = request.gender,
            birthDate = request.birthDate
        )

        return when (val result = patientService.register(command)) {
            is Result.Success -> ResponseEntity
                .status(HttpStatus.CREATED)
                .body(result.data.toResponse())
            is Result.Failure -> throw result.error.toException()
        }
    }

    @PutMapping("/{patientId}")
    fun update(
        @PathVariable patientId: String,
        @Valid @RequestBody request: UpdatePatientRequest
    ): ResponseEntity<PatientResponse> {
        val command = UpdatePatientCommand(
            patientId = patientId,
            name = request.name,
            gender = request.gender,
            birthDate = request.birthDate,
            version = request.version
        )

        return when (val result = patientService.update(command)) {
            is Result.Success -> ResponseEntity.ok(result.data.toResponse())
            is Result.Failure -> throw result.error.toException()
        }
    }
}

// Extension
fun Patient.toResponse() = PatientResponse(
    patientId = this.patientId,
    name = this.name,
    gender = this.gender,
    birthDate = this.birthDate,
    version = this.version
)
```

---

### 3.4 Infrastructure Layer (Developer)

**파일 위치**: `infrastructure/persistence/JpaPatientRepository.kt`

```kotlin
@Repository
class JpaPatientRepository(
    private val springDataRepository: SpringDataPatientRepository
) : PatientRepository {

    override fun findById(patientId: String): Patient? =
        springDataRepository.findById(patientId).orElse(null)

    override fun save(patient: Patient): Patient =
        springDataRepository.save(patient)

    override fun existsById(patientId: String): Boolean =
        springDataRepository.existsById(patientId)
}

interface SpringDataPatientRepository : JpaRepository<Patient, String>
```

---

### 3.5 예외 처리 확장 (Developer)

**파일 위치**: `common/DomainError.kt`

```kotlin
sealed class DomainError {
    object PatientNotFound : DomainError()
    object PatientAlreadyExists : DomainError()
    object VersionMismatch : DomainError()

    fun toException(): RuntimeException = when (this) {
        is PatientNotFound -> NotFoundException("Patient not found")
        is PatientAlreadyExists -> ConflictException("Patient already exists")
        is VersionMismatch -> ConflictException("Version mismatch")
    }
}

class NotFoundException(message: String) : RuntimeException(message)
class ConflictException(message: String) : RuntimeException(message)
```

**GlobalExceptionHandler 확장**:

```kotlin
@ExceptionHandler(NotFoundException::class)
fun handleNotFound(ex: NotFoundException): ResponseEntity<ErrorResponse> {
    return ResponseEntity.status(HttpStatus.NOT_FOUND)
        .body(ErrorResponse("NOT_FOUND", ex.message ?: "Resource not found"))
}

@ExceptionHandler(ConflictException::class)
fun handleConflict(ex: ConflictException): ResponseEntity<ErrorResponse> {
    return ResponseEntity.status(HttpStatus.CONFLICT)
        .body(ErrorResponse("CONFLICT", ex.message ?: "Resource conflict"))
}

@ExceptionHandler(OptimisticLockingFailureException::class)
fun handleOptimisticLock(ex: OptimisticLockingFailureException): ResponseEntity<ErrorResponse> {
    return ResponseEntity.status(HttpStatus.CONFLICT)
        .body(ErrorResponse("VERSION_MISMATCH", "Resource was modified by another request"))
}
```

---

## 테스트 케이스 (QA)

### 3.6 단위 테스트

```kotlin
class PatientServiceTest : BehaviorSpec({
    val patientRepository = mockk<PatientRepository>()
    val patientService = PatientService(patientRepository)

    Given("환자가 존재하고") {
        val patient = Patient("P001", "홍길동", "M", LocalDate.of(1990, 1, 1), version = 1)
        every { patientRepository.findById("P001") } returns patient
        every { patientRepository.save(any()) } answers { firstArg() }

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

### 3.7 통합 테스트

```kotlin
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class PatientApiTest {

    @Test
    fun `환자 등록 후 수정 시 버전이 다르면 409 Conflict를 반환한다`() {
        // Given: 환자 등록
        val registerRequest = RegisterPatientRequest("P001", "홍길동", "M", LocalDate.of(1990, 1, 1))
        val registerResponse = restTemplate.postForEntity("/api/v1/patients", registerRequest, PatientResponse::class.java)

        // When: 잘못된 버전으로 수정 요청
        val updateRequest = UpdatePatientRequest("김철수", "M", LocalDate.of(1990, 1, 1), version = 999)
        val updateResponse = restTemplate.exchange(
            "/api/v1/patients/P001",
            HttpMethod.PUT,
            HttpEntity(updateRequest, authHeaders),
            ErrorResponse::class.java
        )

        // Then: 409 Conflict
        updateResponse.statusCode shouldBe HttpStatus.CONFLICT
    }
}
```

---

## 완료 조건

- [ ] POST /api/v1/patients 정상 동작
- [ ] PUT /api/v1/patients/{id} 정상 동작
- [ ] version 불일치 시 409 Conflict 반환
- [ ] @Version을 통한 JPA Optimistic Lock 동작 확인
- [ ] 단위 테스트 통과
- [ ] 통합 테스트 통과

---

## 다음 Phase 연계

Phase 4에서 Vital 데이터 저장 시 `patient_id`가 존재하는지 검증해야 합니다.
