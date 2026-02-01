package com.aitrics.vital.domain.model

import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue

/**
 * VitalType 열거형 단위 테스트
 *
 * 테스트 범위:
 * - 모든 enum 값 존재 확인
 * - enum 값 이름 및 순서 테스트
 */
@DisplayName("VitalType Enum Tests")
class VitalTypeTest {

    @Nested
    @DisplayName("VitalType 값 존재 테스트")
    inner class ValueExistenceTests {

        @Test
        @DisplayName("모든 예상 VitalType 값이 존재해야 함")
        fun `should have all expected vital type values`() {
            // Arrange
            val expectedValues = setOf("HR", "RR", "SBP", "DBP", "SpO2", "BT")

            // Act
            val actualValues = VitalType.entries.map { it.name }.toSet()

            // Assert
            assertEquals(expectedValues, actualValues)
        }

        @Test
        @DisplayName("정확히 6개의 VitalType이 존재해야 함")
        fun `should have exactly 6 vital types`() {
            // Assert
            assertEquals(6, VitalType.entries.size)
        }

        @Test
        @DisplayName("HR (심박수) 타입이 존재해야 함")
        fun `should have HR type for heart rate`() {
            // Assert
            assertTrue(VitalType.entries.contains(VitalType.HR))
        }

        @Test
        @DisplayName("RR (호흡수) 타입이 존재해야 함")
        fun `should have RR type for respiratory rate`() {
            // Assert
            assertTrue(VitalType.entries.contains(VitalType.RR))
        }

        @Test
        @DisplayName("SBP (수축기 혈압) 타입이 존재해야 함")
        fun `should have SBP type for systolic blood pressure`() {
            // Assert
            assertTrue(VitalType.entries.contains(VitalType.SBP))
        }

        @Test
        @DisplayName("DBP (이완기 혈압) 타입이 존재해야 함")
        fun `should have DBP type for diastolic blood pressure`() {
            // Assert
            assertTrue(VitalType.entries.contains(VitalType.DBP))
        }

        @Test
        @DisplayName("SpO2 (산소포화도) 타입이 존재해야 함")
        fun `should have SpO2 type for oxygen saturation`() {
            // Assert
            assertTrue(VitalType.entries.contains(VitalType.SpO2))
        }

        @Test
        @DisplayName("BT (체온) 타입이 존재해야 함")
        fun `should have BT type for body temperature`() {
            // Assert
            assertTrue(VitalType.entries.contains(VitalType.BT))
        }
    }

    @Nested
    @DisplayName("VitalType 변환 테스트")
    inner class ConversionTests {

        @Test
        @DisplayName("문자열로부터 VitalType.valueOf가 동작해야 함")
        fun `should convert from string using valueOf`() {
            // Act & Assert
            assertAll(
                { assertEquals(VitalType.HR, VitalType.valueOf("HR")) },
                { assertEquals(VitalType.RR, VitalType.valueOf("RR")) },
                { assertEquals(VitalType.SBP, VitalType.valueOf("SBP")) },
                { assertEquals(VitalType.DBP, VitalType.valueOf("DBP")) },
                { assertEquals(VitalType.SpO2, VitalType.valueOf("SpO2")) },
                { assertEquals(VitalType.BT, VitalType.valueOf("BT")) }
            )
        }

        @Test
        @DisplayName("name 프로퍼티가 올바른 문자열을 반환해야 함")
        fun `should return correct name string`() {
            // Act & Assert
            assertAll(
                { assertEquals("HR", VitalType.HR.name) },
                { assertEquals("RR", VitalType.RR.name) },
                { assertEquals("SBP", VitalType.SBP.name) },
                { assertEquals("DBP", VitalType.DBP.name) },
                { assertEquals("SpO2", VitalType.SpO2.name) },
                { assertEquals("BT", VitalType.BT.name) }
            )
        }

        @Test
        @DisplayName("ordinal이 정의된 순서대로 할당되어야 함")
        fun `should have correct ordinal values`() {
            // Assert - 열거형 선언 순서대로 0부터 시작
            assertAll(
                { assertEquals(0, VitalType.HR.ordinal) },
                { assertEquals(1, VitalType.RR.ordinal) },
                { assertEquals(2, VitalType.SBP.ordinal) },
                { assertEquals(3, VitalType.DBP.ordinal) },
                { assertEquals(4, VitalType.SpO2.ordinal) },
                { assertEquals(5, VitalType.BT.ordinal) }
            )
        }
    }

    @Nested
    @DisplayName("VitalType 동등성 테스트")
    inner class EqualityTests {

        @Test
        @DisplayName("같은 VitalType 값은 동일해야 함")
        fun `should be equal when same value`() {
            // Assert
            assertEquals(VitalType.HR, VitalType.HR)
        }

        @Test
        @DisplayName("다른 VitalType 값은 동일하지 않아야 함")
        fun `should not be equal when different value`() {
            // Assert
            assertTrue(VitalType.HR != VitalType.SBP)
        }

        @Test
        @DisplayName("entries를 통한 반복이 가능해야 함")
        fun `should be iterable via entries`() {
            // Arrange & Act
            val count = VitalType.entries.count()

            // Assert
            assertEquals(6, count)
        }
    }
}
