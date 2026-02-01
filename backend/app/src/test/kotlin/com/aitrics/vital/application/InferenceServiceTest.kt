package com.aitrics.vital.application

import com.aitrics.vital.application.service.AssessRiskCommand
import com.aitrics.vital.application.service.InferenceService
import com.aitrics.vital.common.DomainError
import com.aitrics.vital.common.Result
import com.aitrics.vital.domain.model.RiskAssessment
import com.aitrics.vital.domain.model.RiskLevel
import com.aitrics.vital.domain.model.Vital
import com.aitrics.vital.domain.model.VitalId
import com.aitrics.vital.domain.model.VitalType
import com.aitrics.vital.domain.repository.PatientRepository
import com.aitrics.vital.domain.repository.VitalRepository
import com.aitrics.vital.domain.service.HighHeartRateRule
import com.aitrics.vital.domain.service.LowBloodPressureRule
import com.aitrics.vital.domain.service.LowOxygenSaturationRule
import com.aitrics.vital.domain.service.RiskEvaluator
import com.aitrics.vital.infrastructure.config.AppProperties
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.time.Instant

/**
 * InferenceService 단위 테스트
 */
@DisplayName("InferenceService Tests")
class InferenceServiceTest {

    private lateinit var vitalRepository: VitalRepository
    private lateinit var patientRepository: PatientRepository
    private lateinit var riskEvaluator: RiskEvaluator
    private lateinit var appProperties: AppProperties
    private lateinit var inferenceService: InferenceService

    @BeforeEach
    fun setUp() {
        vitalRepository = mockk()
        patientRepository = mockk()

        val rules = listOf(
            HighHeartRateRule(),
            LowBloodPressureRule(),
            LowOxygenSaturationRule()
        )
        riskEvaluator = RiskEvaluator(rules)

        appProperties = mockk()
        every { appProperties.inference.timeWindowHours } returns 24

        inferenceService = InferenceService(
            vitalRepository,
            patientRepository,
            riskEvaluator,
            appProperties
        )
    }

    @Nested
    @DisplayName("assessRisk 테스트")
    inner class AssessRiskTests {

        @Test
        @DisplayName("데이터 없을 때 LOW 위험도 반환")
        fun `should return LOW risk when no vital data`() {
            // Arrange
            val command = AssessRiskCommand(patientId = "P001")

            every { patientRepository.existsById("P001") } returns true
            every { vitalRepository.findByPatientIdAndTimeRange(any(), any(), any(), any()) } returns emptyList()

            // Act
            val result = inferenceService.assessVitalRisk(command)

            // Assert
            assertTrue(result is Result.Success)
            val success = result as Result.Success<RiskAssessment>
            assertEquals(RiskLevel.LOW, success.data.riskLevel)
            assertTrue(success.data.triggeredRules.isEmpty())
        }

        @Test
        @DisplayName("환자가 존재하지 않을 때 실패")
        fun `should fail when patient not found`() {
            // Arrange
            val command = AssessRiskCommand(patientId = "P999")

            every { patientRepository.existsById("P999") } returns false

            // Act
            val result = inferenceService.assessVitalRisk(command)

            // Assert
            assertTrue(result is Result.Failure)
            val failure = result as Result.Failure
            assertTrue(failure.error is DomainError.Patient.NotFound)
        }

        @Test
        @DisplayName("HIGH 위험도 - 3개 규칙 트리거")
        fun `should return HIGH risk when multiple rules triggered`() {
            // Arrange
            val command = AssessRiskCommand(patientId = "P001")
            val now = Instant.now()

            val vitals = listOf(
                Vital(VitalId("P001", now, VitalType.HR), 130.0),   // HR > 120 트리거
                Vital(VitalId("P001", now, VitalType.SBP), 85.0),   // SBP < 90 트리거
                Vital(VitalId("P001", now, VitalType.SpO2), 88.0)   // SpO2 < 90 트리거
            )

            every { patientRepository.existsById("P001") } returns true
            every { vitalRepository.findByPatientIdAndTimeRange(any(), any(), any(), any()) } returns vitals

            // Act
            val result = inferenceService.assessVitalRisk(command)

            // Assert
            assertTrue(result is Result.Success)
            val success = result as Result.Success<RiskAssessment>
            assertEquals(RiskLevel.HIGH, success.data.riskLevel)
            assertEquals(3, success.data.triggeredRules.size)
        }

        @Test
        @DisplayName("MEDIUM 위험도 - 1개 규칙 트리거")
        fun `should return MEDIUM risk when one rule triggered`() {
            // Arrange
            val command = AssessRiskCommand(patientId = "P001")
            val now = Instant.now()

            val vitals = listOf(
                Vital(VitalId("P001", now, VitalType.HR), 130.0),   // HR > 120 트리거
                Vital(VitalId("P001", now, VitalType.SBP), 120.0),  // 정상
                Vital(VitalId("P001", now, VitalType.SpO2), 98.0)   // 정상
            )

            every { patientRepository.existsById("P001") } returns true
            every { vitalRepository.findByPatientIdAndTimeRange(any(), any(), any(), any()) } returns vitals

            // Act
            val result = inferenceService.assessVitalRisk(command)

            // Assert
            assertTrue(result is Result.Success)
            val success = result as Result.Success<RiskAssessment>
            assertEquals(RiskLevel.MEDIUM, success.data.riskLevel)
            assertEquals(1, success.data.triggeredRules.size)
        }

        @Test
        @DisplayName("LOW 위험도 - 모든 값 정상")
        fun `should return LOW risk when all values normal`() {
            // Arrange
            val command = AssessRiskCommand(patientId = "P001")
            val now = Instant.now()

            val vitals = listOf(
                Vital(VitalId("P001", now, VitalType.HR), 80.0),    // 정상
                Vital(VitalId("P001", now, VitalType.SBP), 120.0),  // 정상
                Vital(VitalId("P001", now, VitalType.SpO2), 98.0)   // 정상
            )

            every { patientRepository.existsById("P001") } returns true
            every { vitalRepository.findByPatientIdAndTimeRange(any(), any(), any(), any()) } returns vitals

            // Act
            val result = inferenceService.assessVitalRisk(command)

            // Assert
            assertTrue(result is Result.Success)
            val success = result as Result.Success<RiskAssessment>
            assertEquals(RiskLevel.LOW, success.data.riskLevel)
            assertTrue(success.data.triggeredRules.isEmpty())
        }
    }

    @Nested
    @DisplayName("경계값 테스트")
    inner class BoundaryValueTests {

        @Test
        @DisplayName("HR = 120 (경계값) - 트리거 안됨")
        fun `should not trigger when HR exactly 120`() {
            val command = AssessRiskCommand(patientId = "P001")
            val now = Instant.now()

            val vitals = listOf(
                Vital(VitalId("P001", now, VitalType.HR), 120.0)  // 경계값
            )

            every { patientRepository.existsById("P001") } returns true
            every { vitalRepository.findByPatientIdAndTimeRange(any(), any(), any(), any()) } returns vitals

            val result = inferenceService.assessVitalRisk(command)

            assertTrue(result is Result.Success)
            val success = result as Result.Success<RiskAssessment>
            assertEquals(RiskLevel.LOW, success.data.riskLevel)
        }

        @Test
        @DisplayName("HR = 121 (경계값 초과) - 트리거됨")
        fun `should trigger when HR is 121`() {
            val command = AssessRiskCommand(patientId = "P001")
            val now = Instant.now()

            val vitals = listOf(
                Vital(VitalId("P001", now, VitalType.HR), 121.0)  // 경계값 초과
            )

            every { patientRepository.existsById("P001") } returns true
            every { vitalRepository.findByPatientIdAndTimeRange(any(), any(), any(), any()) } returns vitals

            val result = inferenceService.assessVitalRisk(command)

            assertTrue(result is Result.Success)
            val success = result as Result.Success<RiskAssessment>
            assertEquals(RiskLevel.MEDIUM, success.data.riskLevel)
        }

        @Test
        @DisplayName("SBP = 90 (경계값) - 트리거 안됨")
        fun `should not trigger when SBP exactly 90`() {
            val command = AssessRiskCommand(patientId = "P001")
            val now = Instant.now()

            val vitals = listOf(
                Vital(VitalId("P001", now, VitalType.SBP), 90.0)  // 경계값
            )

            every { patientRepository.existsById("P001") } returns true
            every { vitalRepository.findByPatientIdAndTimeRange(any(), any(), any(), any()) } returns vitals

            val result = inferenceService.assessVitalRisk(command)

            assertTrue(result is Result.Success)
            val success = result as Result.Success<RiskAssessment>
            assertEquals(RiskLevel.LOW, success.data.riskLevel)
        }

        @Test
        @DisplayName("SpO2 = 89 (경계값 미만) - 트리거됨")
        fun `should trigger when SpO2 is 89`() {
            val command = AssessRiskCommand(patientId = "P001")
            val now = Instant.now()

            val vitals = listOf(
                Vital(VitalId("P001", now, VitalType.SpO2), 89.0)  // 경계값 미만
            )

            every { patientRepository.existsById("P001") } returns true
            every { vitalRepository.findByPatientIdAndTimeRange(any(), any(), any(), any()) } returns vitals

            val result = inferenceService.assessVitalRisk(command)

            assertTrue(result is Result.Success)
            val success = result as Result.Success<RiskAssessment>
            assertEquals(RiskLevel.MEDIUM, success.data.riskLevel)
        }
    }
}
