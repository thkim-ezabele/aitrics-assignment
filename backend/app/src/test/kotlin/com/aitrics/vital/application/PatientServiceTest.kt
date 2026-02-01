package com.aitrics.vital.application

import com.aitrics.vital.application.service.PatientService
import com.aitrics.vital.application.service.RegisterPatientCommand
import com.aitrics.vital.application.service.UpdatePatientCommand
import com.aitrics.vital.common.DomainError
import com.aitrics.vital.common.Result
import com.aitrics.vital.domain.model.Patient
import com.aitrics.vital.domain.repository.PatientRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.time.LocalDate

/**
 * PatientService 단위 테스트
 */
@DisplayName("PatientService Tests")
class PatientServiceTest {

    private lateinit var patientRepository: PatientRepository
    private lateinit var patientService: PatientService

    @BeforeEach
    fun setUp() {
        patientRepository = mockk()
        patientService = PatientService(patientRepository)
    }

    @Nested
    @DisplayName("register() 테스트")
    inner class RegisterTests {

        @Test
        @DisplayName("성공: 새 환자 등록")
        fun `should register new patient successfully`() {
            // Arrange
            val command = RegisterPatientCommand(
                patientId = "P001",
                name = "홍길동",
                gender = "M",
                birthDate = LocalDate.of(1990, 1, 15)
            )

            every { patientRepository.existsById("P001") } returns false
            every { patientRepository.save(any()) } answers { firstArg<Patient>() }

            // Act
            val result = patientService.register(command)

            // Assert
            assertTrue(result is Result.Success)
            val success = result as Result.Success
            assertEquals("P001", success.data.patientId)
            assertEquals("홍길동", success.data.name)
            assertEquals("M", success.data.gender)
            assertEquals(LocalDate.of(1990, 1, 15), success.data.birthDate)

            verify(exactly = 1) { patientRepository.existsById("P001") }
            verify(exactly = 1) { patientRepository.save(any()) }
        }

        @Test
        @DisplayName("실패: 이미 존재하는 환자 ID로 등록 시도")
        fun `should fail when patient already exists`() {
            // Arrange
            val command = RegisterPatientCommand(
                patientId = "P001",
                name = "홍길동",
                gender = "M",
                birthDate = LocalDate.of(1990, 1, 15)
            )

            every { patientRepository.existsById("P001") } returns true

            // Act
            val result = patientService.register(command)

            // Assert
            assertTrue(result is Result.Failure)
            val failure = result as Result.Failure
            assertTrue(failure.error is DomainError.Patient.AlreadyExists)

            verify(exactly = 1) { patientRepository.existsById("P001") }
            verify(exactly = 0) { patientRepository.save(any()) }
        }
    }

    @Nested
    @DisplayName("update() 테스트")
    inner class UpdateTests {

        @Test
        @DisplayName("성공: 환자 정보 업데이트")
        fun `should update patient successfully`() {
            // Arrange
            val existingPatient = Patient(
                patientId = "P001",
                name = "홍길동",
                gender = "M",
                birthDate = LocalDate.of(1990, 1, 15)
            )

            val command = UpdatePatientCommand(
                patientId = "P001",
                name = "홍길순",
                gender = "F",
                birthDate = LocalDate.of(1991, 2, 20),
                version = 0
            )

            every { patientRepository.findById("P001") } returns existingPatient
            every { patientRepository.save(any()) } answers { firstArg<Patient>() }

            // Act
            val result = patientService.update(command)

            // Assert
            assertTrue(result is Result.Success)
            val success = result as Result.Success
            assertEquals("홍길순", success.data.name)
            assertEquals("F", success.data.gender)
            assertEquals(LocalDate.of(1991, 2, 20), success.data.birthDate)

            verify(exactly = 1) { patientRepository.findById("P001") }
            verify(exactly = 1) { patientRepository.save(any()) }
        }

        @Test
        @DisplayName("실패: 존재하지 않는 환자 업데이트 시도")
        fun `should fail when patient not found`() {
            // Arrange
            val command = UpdatePatientCommand(
                patientId = "P999",
                name = "홍길순",
                gender = "F",
                birthDate = LocalDate.of(1991, 2, 20),
                version = 0
            )

            every { patientRepository.findById("P999") } returns null

            // Act
            val result = patientService.update(command)

            // Assert
            assertTrue(result is Result.Failure)
            val failure = result as Result.Failure
            assertTrue(failure.error is DomainError.Patient.NotFound)

            verify(exactly = 1) { patientRepository.findById("P999") }
            verify(exactly = 0) { patientRepository.save(any()) }
        }

        @Test
        @DisplayName("실패: 버전 불일치 (낙관적 잠금 실패)")
        fun `should fail when version mismatch`() {
            // Arrange
            val existingPatient = Patient(
                patientId = "P001",
                name = "홍길동",
                gender = "M",
                birthDate = LocalDate.of(1990, 1, 15)
            )

            val command = UpdatePatientCommand(
                patientId = "P001",
                name = "홍길순",
                gender = "F",
                birthDate = LocalDate.of(1991, 2, 20),
                version = 5  // 잘못된 버전 (실제는 0)
            )

            every { patientRepository.findById("P001") } returns existingPatient

            // Act
            val result = patientService.update(command)

            // Assert
            assertTrue(result is Result.Failure)
            val failure = result as Result.Failure
            assertTrue(failure.error is DomainError.Concurrency.VersionMismatch)

            verify(exactly = 1) { patientRepository.findById("P001") }
            verify(exactly = 0) { patientRepository.save(any()) }
        }
    }

    @Nested
    @DisplayName("findById() 테스트")
    inner class FindByIdTests {

        @Test
        @DisplayName("성공: 존재하는 환자 조회")
        fun `should find existing patient`() {
            // Arrange
            val existingPatient = Patient(
                patientId = "P001",
                name = "홍길동",
                gender = "M",
                birthDate = LocalDate.of(1990, 1, 15)
            )

            every { patientRepository.findById("P001") } returns existingPatient

            // Act
            val result = patientService.findById("P001")

            // Assert
            assertTrue(result is Result.Success)
            val success = result as Result.Success
            assertEquals("P001", success.data.patientId)
            assertEquals("홍길동", success.data.name)

            verify(exactly = 1) { patientRepository.findById("P001") }
        }

        @Test
        @DisplayName("실패: 존재하지 않는 환자 조회")
        fun `should fail when patient not found`() {
            // Arrange
            every { patientRepository.findById("P999") } returns null

            // Act
            val result = patientService.findById("P999")

            // Assert
            assertTrue(result is Result.Failure)
            val failure = result as Result.Failure
            assertTrue(failure.error is DomainError.Patient.NotFound)

            verify(exactly = 1) { patientRepository.findById("P999") }
        }
    }

    @Nested
    @DisplayName("Result 패턴 동작 테스트")
    inner class ResultPatternTests {

        @Test
        @DisplayName("Success 결과의 isSuccess가 true여야 함")
        fun `should return isSuccess true for success result`() {
            // Arrange
            val command = RegisterPatientCommand(
                patientId = "P001",
                name = "홍길동",
                gender = "M",
                birthDate = LocalDate.of(1990, 1, 15)
            )

            every { patientRepository.existsById("P001") } returns false
            every { patientRepository.save(any()) } answers { firstArg<Patient>() }

            // Act
            val result = patientService.register(command)

            // Assert
            assertTrue(result.isSuccess)
            assertFalse(result.isFailure)
        }

        @Test
        @DisplayName("Failure 결과의 isFailure가 true여야 함")
        fun `should return isFailure true for failure result`() {
            // Arrange
            every { patientRepository.findById("P999") } returns null

            // Act
            val result = patientService.findById("P999")

            // Assert
            assertTrue(result.isFailure)
            assertFalse(result.isSuccess)
        }
    }
}
