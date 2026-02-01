package com.aitrics.vital.domain.rule

import com.aitrics.vital.domain.model.VitalType
import com.aitrics.vital.domain.service.HighHeartRateRule
import com.aitrics.vital.domain.service.LowBloodPressureRule
import com.aitrics.vital.domain.service.LowOxygenSaturationRule
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue

/**
 * Risk Rules 단위 테스트
 *
 * 테스트 범위:
 * - HighHeartRateRule: HR > 120 트리거
 * - LowBloodPressureRule: SBP < 90 트리거
 * - LowOxygenSaturationRule: SpO2 < 90 트리거
 * - 각 규칙의 경계값 테스트
 */
@DisplayName("Risk Rules Tests")
class RiskRulesTest {

    @Nested
    @DisplayName("HighHeartRateRule 테스트")
    inner class HighHeartRateRuleTests {

        private val rule = HighHeartRateRule()

        @Test
        @DisplayName("규칙 설명이 'HR > 120'이어야 함")
        fun `should have correct description`() {
            assertEquals("HR > 120", rule.description)
        }

        @Test
        @DisplayName("대상 VitalType이 HR이어야 함")
        fun `should target HR vital type`() {
            assertEquals(VitalType.HR, rule.targetVitalType)
        }

        @Test
        @DisplayName("HR이 120 초과이면 true를 반환해야 함")
        fun `should trigger when HR greater than 120`() {
            // Arrange & Act & Assert
            assertTrue(rule.evaluate(121.0))
            assertTrue(rule.evaluate(150.0))
            assertTrue(rule.evaluate(200.0))
        }

        @Test
        @DisplayName("HR이 정확히 120이면 false를 반환해야 함 (경계값)")
        fun `should not trigger when HR equals 120`() {
            // Assert
            assertFalse(rule.evaluate(120.0))
        }

        @Test
        @DisplayName("HR이 120 미만이면 false를 반환해야 함")
        fun `should not trigger when HR less than 120`() {
            // Assert
            assertFalse(rule.evaluate(119.0))
            assertFalse(rule.evaluate(60.0))
            assertFalse(rule.evaluate(0.0))
        }

        @Test
        @DisplayName("null 입력이면 false를 반환해야 함")
        fun `should return false for null input`() {
            // Assert
            assertFalse(rule.evaluate(null))
        }

        @ParameterizedTest
        @ValueSource(doubles = [119.0, 119.5, 119.9, 119.99, 119.999])
        @DisplayName("경계값 직전 값들은 트리거되지 않아야 함")
        fun `should not trigger just below boundary`(value: Double) {
            assertFalse(rule.evaluate(value))
        }

        @ParameterizedTest
        @ValueSource(doubles = [120.001, 120.01, 120.1, 120.5, 121.0])
        @DisplayName("경계값 직후 값들은 트리거되어야 함")
        fun `should trigger just above boundary`(value: Double) {
            assertTrue(rule.evaluate(value))
        }
    }

    @Nested
    @DisplayName("LowBloodPressureRule 테스트")
    inner class LowBloodPressureRuleTests {

        private val rule = LowBloodPressureRule()

        @Test
        @DisplayName("규칙 설명이 'SBP < 90'이어야 함")
        fun `should have correct description`() {
            assertEquals("SBP < 90", rule.description)
        }

        @Test
        @DisplayName("대상 VitalType이 SBP이어야 함")
        fun `should target SBP vital type`() {
            assertEquals(VitalType.SBP, rule.targetVitalType)
        }

        @Test
        @DisplayName("SBP가 90 미만이면 true를 반환해야 함")
        fun `should trigger when SBP less than 90`() {
            // Assert
            assertTrue(rule.evaluate(89.0))
            assertTrue(rule.evaluate(50.0))
            assertTrue(rule.evaluate(0.0))
        }

        @Test
        @DisplayName("SBP가 정확히 90이면 false를 반환해야 함 (경계값)")
        fun `should not trigger when SBP equals 90`() {
            // Assert
            assertFalse(rule.evaluate(90.0))
        }

        @Test
        @DisplayName("SBP가 90 초과이면 false를 반환해야 함")
        fun `should not trigger when SBP greater than 90`() {
            // Assert
            assertFalse(rule.evaluate(91.0))
            assertFalse(rule.evaluate(120.0))
            assertFalse(rule.evaluate(180.0))
        }

        @Test
        @DisplayName("null 입력이면 false를 반환해야 함")
        fun `should return false for null input`() {
            // Assert
            assertFalse(rule.evaluate(null))
        }

        @ParameterizedTest
        @ValueSource(doubles = [89.0, 89.5, 89.9, 89.99, 89.999])
        @DisplayName("경계값 직전 값들은 트리거되어야 함")
        fun `should trigger just below boundary`(value: Double) {
            assertTrue(rule.evaluate(value))
        }

        @ParameterizedTest
        @ValueSource(doubles = [90.0, 90.001, 90.01, 90.1, 90.5, 91.0])
        @DisplayName("경계값 및 직후 값들은 트리거되지 않아야 함")
        fun `should not trigger at or above boundary`(value: Double) {
            assertFalse(rule.evaluate(value))
        }
    }

    @Nested
    @DisplayName("LowOxygenSaturationRule 테스트")
    inner class LowOxygenSaturationRuleTests {

        private val rule = LowOxygenSaturationRule()

        @Test
        @DisplayName("규칙 설명이 'SpO2 < 90'이어야 함")
        fun `should have correct description`() {
            assertEquals("SpO2 < 90", rule.description)
        }

        @Test
        @DisplayName("대상 VitalType이 SpO2이어야 함")
        fun `should target SpO2 vital type`() {
            assertEquals(VitalType.SpO2, rule.targetVitalType)
        }

        @Test
        @DisplayName("SpO2가 90 미만이면 true를 반환해야 함")
        fun `should trigger when SpO2 less than 90`() {
            // Assert
            assertTrue(rule.evaluate(89.0))
            assertTrue(rule.evaluate(50.0))
            assertTrue(rule.evaluate(0.0))
        }

        @Test
        @DisplayName("SpO2가 정확히 90이면 false를 반환해야 함 (경계값)")
        fun `should not trigger when SpO2 equals 90`() {
            // Assert
            assertFalse(rule.evaluate(90.0))
        }

        @Test
        @DisplayName("SpO2가 90 초과이면 false를 반환해야 함")
        fun `should not trigger when SpO2 greater than 90`() {
            // Assert
            assertFalse(rule.evaluate(91.0))
            assertFalse(rule.evaluate(95.0))
            assertFalse(rule.evaluate(100.0))
        }

        @Test
        @DisplayName("null 입력이면 false를 반환해야 함")
        fun `should return false for null input`() {
            // Assert
            assertFalse(rule.evaluate(null))
        }

        @ParameterizedTest
        @ValueSource(doubles = [89.0, 89.5, 89.9, 89.99, 89.999])
        @DisplayName("경계값 직전 값들은 트리거되어야 함")
        fun `should trigger just below boundary`(value: Double) {
            assertTrue(rule.evaluate(value))
        }

        @ParameterizedTest
        @ValueSource(doubles = [90.0, 90.001, 90.01, 90.1, 90.5, 91.0])
        @DisplayName("경계값 및 직후 값들은 트리거되지 않아야 함")
        fun `should not trigger at or above boundary`(value: Double) {
            assertFalse(rule.evaluate(value))
        }
    }

    @Nested
    @DisplayName("규칙 조합 테스트")
    inner class RuleCombinationTests {

        private val hrRule = HighHeartRateRule()
        private val sbpRule = LowBloodPressureRule()
        private val spo2Rule = LowOxygenSaturationRule()
        private val allRules = listOf(hrRule, sbpRule, spo2Rule)

        @Test
        @DisplayName("모든 규칙이 서로 다른 VitalType을 대상으로 해야 함")
        fun `should target different vital types`() {
            // Arrange & Act
            val targetTypes = allRules.map { it.targetVitalType }.toSet()

            // Assert
            assertEquals(3, targetTypes.size)
            assertTrue(targetTypes.containsAll(listOf(VitalType.HR, VitalType.SBP, VitalType.SpO2)))
        }

        @Test
        @DisplayName("정상 범위의 값들은 어떤 규칙도 트리거하지 않아야 함")
        fun `should not trigger any rule with normal values`() {
            // Arrange
            val normalAverages = mapOf(
                VitalType.HR to 75.0,    // 정상 심박수
                VitalType.SBP to 120.0,  // 정상 수축기 혈압
                VitalType.SpO2 to 98.0   // 정상 산소포화도
            )

            // Act
            val triggeredRules = allRules.filter { rule ->
                rule.evaluate(normalAverages[rule.targetVitalType])
            }

            // Assert
            assertTrue(triggeredRules.isEmpty())
        }

        @Test
        @DisplayName("모든 위험 값에서 모든 규칙이 트리거되어야 함")
        fun `should trigger all rules with all abnormal values`() {
            // Arrange
            val abnormalAverages = mapOf(
                VitalType.HR to 130.0,   // 빈맥
                VitalType.SBP to 80.0,   // 저혈압
                VitalType.SpO2 to 85.0   // 저산소증
            )

            // Act
            val triggeredRules = allRules.filter { rule ->
                rule.evaluate(abnormalAverages[rule.targetVitalType])
            }

            // Assert
            assertEquals(3, triggeredRules.size)
        }

        @Test
        @DisplayName("일부 위험 값에서 해당 규칙만 트리거되어야 함")
        fun `should trigger only relevant rules with partial abnormal values`() {
            // Arrange - HR만 비정상
            val partialAbnormalAverages = mapOf(
                VitalType.HR to 130.0,   // 빈맥 (트리거)
                VitalType.SBP to 120.0,  // 정상 (비트리거)
                VitalType.SpO2 to 98.0   // 정상 (비트리거)
            )

            // Act
            val triggeredRules = allRules.filter { rule ->
                rule.evaluate(partialAbnormalAverages[rule.targetVitalType])
            }

            // Assert
            assertEquals(1, triggeredRules.size)
            assertEquals("HR > 120", triggeredRules.first().description)
        }

        @Test
        @DisplayName("빈 맵에서는 어떤 규칙도 트리거되지 않아야 함")
        fun `should not trigger any rule with empty averages`() {
            // Arrange
            val emptyAverages = emptyMap<VitalType, Double>()

            // Act
            val triggeredRules = allRules.filter { rule ->
                rule.evaluate(emptyAverages[rule.targetVitalType])
            }

            // Assert
            assertTrue(triggeredRules.isEmpty())
        }
    }
}
