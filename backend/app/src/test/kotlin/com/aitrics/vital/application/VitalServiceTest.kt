package com.aitrics.vital.application

import com.aitrics.vital.application.service.UpsertAction
import com.aitrics.vital.application.service.UpsertResult
import com.aitrics.vital.application.service.UpsertVitalCommand
import com.aitrics.vital.application.service.VitalQuery
import com.aitrics.vital.application.service.VitalService
import com.aitrics.vital.common.DomainError
import com.aitrics.vital.common.Result
import com.aitrics.vital.domain.model.Vital
import com.aitrics.vital.domain.model.VitalId
import com.aitrics.vital.domain.model.VitalType
import com.aitrics.vital.domain.repository.PatientRepository
import com.aitrics.vital.domain.repository.VitalRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.time.Instant

/**
 * VitalService 단위 테스트
 */
@DisplayName("VitalService Tests")
class VitalServiceTest {

    private lateinit var vitalRepository: VitalRepository
    private lateinit var patientRepository: PatientRepository
    private lateinit var vitalService: VitalService

    @BeforeEach
    fun setUp() {
        vitalRepository = mockk()
        patientRepository = mockk()
        vitalService = VitalService(vitalRepository, patientRepository)
    }

    @Nested
    @DisplayName("upsert() CREATE 시나리오 테스트")
    inner class UpsertCreateTests {

        @Test
        @DisplayName("성공: 새 Vital 데이터 생성")
        fun `should create new vital when not exists`() {
            // Arrange
            val command = UpsertVitalCommand(
                patientId = "P001",
                recordedAt = Instant.parse("2024-01-15T10:30:00Z"),
                vitalType = VitalType.HR,
                value = 72.0,
                version = 0
            )

            val vitalId = VitalId(
                patientId = command.patientId,
                recordedAt = command.recordedAt,
                vitalType = command.vitalType
            )

            every { patientRepository.existsById("P001") } returns true
            every { vitalRepository.findById(vitalId) } returns null
            every { vitalRepository.save(any()) } answers { firstArg<Vital>() }

            // Act
            val result = vitalService.upsert(command)

            // Assert
            assertTrue(result is Result.Success)
            val success = result as Result.Success
            val upsertResult = success.data as UpsertResult
            assertEquals(UpsertAction.CREATED, upsertResult.action)
            assertEquals(72.0, upsertResult.vital.value)
            assertEquals(VitalType.HR, upsertResult.vital.id.vitalType)

            verify(exactly = 1) { patientRepository.existsById("P001") }
            verify(exactly = 1) { vitalRepository.findById(vitalId) }
            verify(exactly = 1) { vitalRepository.save(any()) }
        }

        @Test
        @DisplayName("실패: 환자가 존재하지 않을 때 CREATE 시도")
        fun `should fail create when patient not found`() {
            // Arrange
            val command = UpsertVitalCommand(
                patientId = "P999",
                recordedAt = Instant.parse("2024-01-15T10:30:00Z"),
                vitalType = VitalType.HR,
                value = 72.0,
                version = 0
            )

            every { patientRepository.existsById("P999") } returns false

            // Act
            val result = vitalService.upsert(command)

            // Assert
            assertTrue(result is Result.Failure)
            val failure = result as Result.Failure
            assertTrue(failure.error is DomainError.Patient.NotFound)

            verify(exactly = 1) { patientRepository.existsById("P999") }
            verify(exactly = 0) { vitalRepository.findById(any()) }
            verify(exactly = 0) { vitalRepository.save(any()) }
        }
    }

    @Nested
    @DisplayName("upsert() UPDATE 시나리오 테스트")
    inner class UpsertUpdateTests {

        @Test
        @DisplayName("성공: 기존 Vital 데이터 업데이트")
        fun `should update existing vital when found and version matches`() {
            // Arrange
            val recordedAt = Instant.parse("2024-01-15T10:30:00Z")
            val vitalId = VitalId(
                patientId = "P001",
                recordedAt = recordedAt,
                vitalType = VitalType.HR
            )

            val existingVital = Vital(
                id = vitalId,
                value = 72.0,
                version = 1
            )

            val command = UpsertVitalCommand(
                patientId = "P001",
                recordedAt = recordedAt,
                vitalType = VitalType.HR,
                value = 85.0,
                version = 1
            )

            every { patientRepository.existsById("P001") } returns true
            every { vitalRepository.findById(vitalId) } returns existingVital
            every { vitalRepository.save(any()) } answers { firstArg<Vital>() }

            // Act
            val result = vitalService.upsert(command)

            // Assert
            assertTrue(result is Result.Success)
            val success = result as Result.Success
            val upsertResult = success.data as UpsertResult
            assertEquals(UpsertAction.UPDATED, upsertResult.action)
            assertEquals(85.0, upsertResult.vital.value)

            verify(exactly = 1) { vitalRepository.save(any()) }
        }

        @Test
        @DisplayName("실패: 버전 불일치로 UPDATE 실패")
        fun `should fail update when version mismatch`() {
            // Arrange
            val recordedAt = Instant.parse("2024-01-15T10:30:00Z")
            val vitalId = VitalId(
                patientId = "P001",
                recordedAt = recordedAt,
                vitalType = VitalType.HR
            )

            val existingVital = Vital(
                id = vitalId,
                value = 72.0,
                version = 2
            )

            val command = UpsertVitalCommand(
                patientId = "P001",
                recordedAt = recordedAt,
                vitalType = VitalType.HR,
                value = 85.0,
                version = 1
            )

            every { patientRepository.existsById("P001") } returns true
            every { vitalRepository.findById(vitalId) } returns existingVital

            // Act
            val result = vitalService.upsert(command)

            // Assert
            assertTrue(result is Result.Failure)
            val failure = result as Result.Failure
            assertTrue(failure.error is DomainError.Concurrency.VersionMismatch)

            verify(exactly = 0) { vitalRepository.save(any()) }
        }
    }

    @Nested
    @DisplayName("findByPatientAndTimeRange() 테스트")
    inner class FindByPatientAndTimeRangeTests {

        @Test
        @DisplayName("성공: 시간 범위 내 Vital 데이터 조회")
        fun `should find vitals within time range`() {
            // Arrange
            val from = Instant.parse("2024-01-15T00:00:00Z")
            val to = Instant.parse("2024-01-15T23:59:59Z")

            val query = VitalQuery(
                patientId = "P001",
                from = from,
                to = to
            )

            val vitals = listOf(
                Vital(
                    id = VitalId("P001", Instant.parse("2024-01-15T10:00:00Z"), VitalType.HR),
                    value = 72.0
                ),
                Vital(
                    id = VitalId("P001", Instant.parse("2024-01-15T14:00:00Z"), VitalType.HR),
                    value = 78.0
                )
            )

            every { patientRepository.existsById("P001") } returns true
            every { vitalRepository.findByPatientIdAndTimeRange("P001", from, to, null) } returns vitals

            // Act
            val result = vitalService.findByPatientAndTimeRange(query)

            // Assert
            assertTrue(result is Result.Success)
            val success = result as Result.Success
            assertEquals(2, success.data.size)

            verify(exactly = 1) { patientRepository.existsById("P001") }
        }

        @Test
        @DisplayName("성공: 결과가 없을 때 빈 리스트 반환")
        fun `should return empty list when no vitals found`() {
            // Arrange
            val from = Instant.parse("2024-01-15T00:00:00Z")
            val to = Instant.parse("2024-01-15T23:59:59Z")

            val query = VitalQuery(
                patientId = "P001",
                from = from,
                to = to
            )

            every { patientRepository.existsById("P001") } returns true
            every { vitalRepository.findByPatientIdAndTimeRange("P001", from, to, null) } returns emptyList()

            // Act
            val result = vitalService.findByPatientAndTimeRange(query)

            // Assert
            assertTrue(result is Result.Success)
            val success = result as Result.Success
            assertTrue(success.data.isEmpty())
        }

        @Test
        @DisplayName("실패: 환자가 존재하지 않을 때 조회 시도")
        fun `should fail when patient not found`() {
            // Arrange
            val query = VitalQuery(
                patientId = "P999",
                from = Instant.parse("2024-01-15T00:00:00Z"),
                to = Instant.parse("2024-01-15T23:59:59Z")
            )

            every { patientRepository.existsById("P999") } returns false

            // Act
            val result = vitalService.findByPatientAndTimeRange(query)

            // Assert
            assertTrue(result is Result.Failure)
            val failure = result as Result.Failure
            assertTrue(failure.error is DomainError.Patient.NotFound)

            verify(exactly = 0) { vitalRepository.findByPatientIdAndTimeRange(any(), any(), any(), any()) }
        }
    }
}
