package com.aitrics.vital.domain.model

import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertAll
import java.time.Instant
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue

/**
 * Vital 엔티티 단위 테스트
 *
 * 테스트 범위:
 * - 엔티티 생성 테스트
 * - update() 메서드 테스트
 * - VitalId 복합 키 동등성 테스트
 */
@DisplayName("Vital Entity Tests")
class VitalTest {

    @Nested
    @DisplayName("Vital 생성 테스트")
    inner class CreationTests {

        @Test
        @DisplayName("모든 필드가 올바르게 설정된 Vital 생성")
        fun `should create vital with all fields`() {
            // Arrange
            val vitalId = VitalId(
                patientId = "P001",
                recordedAt = Instant.parse("2024-01-15T10:30:00Z"),
                vitalType = VitalType.HR
            )
            val value = 72.0

            // Act
            val vital = Vital(
                id = vitalId,
                value = value
            )

            // Assert
            assertAll(
                { assertEquals(vitalId, vital.id) },
                { assertEquals(value, vital.value) },
                { assertEquals(1L, vital.version) }
            )
        }

        @Test
        @DisplayName("기본 version은 1이어야 함")
        fun `should have default version of 1`() {
            // Arrange & Act
            val vital = Vital(
                id = VitalId(
                    patientId = "P001",
                    recordedAt = Instant.now(),
                    vitalType = VitalType.HR
                ),
                value = 72.0
            )

            // Assert
            assertEquals(1L, vital.version)
        }

        @Test
        @DisplayName("createdAt은 생성 시점에 자동 설정되어야 함")
        fun `should set createdAt automatically`() {
            // Arrange
            val beforeCreation = Instant.now()

            // Act
            val vital = Vital(
                id = VitalId(
                    patientId = "P001",
                    recordedAt = Instant.now(),
                    vitalType = VitalType.HR
                ),
                value = 72.0
            )
            val afterCreation = Instant.now()

            // Assert
            assertTrue(vital.createdAt >= beforeCreation && vital.createdAt <= afterCreation)
        }

        @Test
        @DisplayName("각 VitalType으로 Vital 생성 가능")
        fun `should create vital with each VitalType`() {
            // Arrange & Act & Assert
            VitalType.entries.forEach { vitalType ->
                val vital = Vital(
                    id = VitalId(
                        patientId = "P001",
                        recordedAt = Instant.now(),
                        vitalType = vitalType
                    ),
                    value = 100.0
                )
                assertEquals(vitalType, vital.id.vitalType)
            }
        }
    }

    @Nested
    @DisplayName("Vital.update() 테스트")
    inner class UpdateTests {

        @Test
        @DisplayName("value를 올바르게 업데이트해야 함")
        fun `should update value correctly`() {
            // Arrange
            val vital = Vital(
                id = VitalId(
                    patientId = "P001",
                    recordedAt = Instant.now(),
                    vitalType = VitalType.HR
                ),
                value = 72.0
            )
            val newValue = 85.0

            // Act
            vital.update(newValue)

            // Assert
            assertEquals(newValue, vital.value)
        }

        @Test
        @DisplayName("update 시 updatedAt이 갱신되어야 함")
        fun `should update updatedAt when update is called`() {
            // Arrange
            val vital = Vital(
                id = VitalId(
                    patientId = "P001",
                    recordedAt = Instant.now(),
                    vitalType = VitalType.HR
                ),
                value = 72.0
            )
            val originalUpdatedAt = vital.updatedAt

            // 시간 차이를 위해 약간 대기
            Thread.sleep(10)

            // Act
            vital.update(85.0)

            // Assert
            assertTrue(vital.updatedAt > originalUpdatedAt)
        }

        @Test
        @DisplayName("id는 update로 변경되지 않아야 함 (불변)")
        fun `should not change id on update`() {
            // Arrange
            val originalId = VitalId(
                patientId = "P001",
                recordedAt = Instant.parse("2024-01-15T10:30:00Z"),
                vitalType = VitalType.HR
            )
            val vital = Vital(id = originalId, value = 72.0)

            // Act
            vital.update(100.0)

            // Assert
            assertEquals(originalId, vital.id)
        }

        @Test
        @DisplayName("경계값으로 업데이트 가능해야 함")
        fun `should handle boundary values on update`() {
            // Arrange
            val vital = Vital(
                id = VitalId(
                    patientId = "P001",
                    recordedAt = Instant.now(),
                    vitalType = VitalType.HR
                ),
                value = 72.0
            )

            // Act & Assert - 매우 작은 값
            vital.update(0.0)
            assertEquals(0.0, vital.value)

            // Act & Assert - 매우 큰 값
            vital.update(999.9)
            assertEquals(999.9, vital.value)

            // Act & Assert - 음수 값
            vital.update(-10.0)
            assertEquals(-10.0, vital.value)
        }
    }
}

/**
 * VitalId 복합 키 단위 테스트
 */
@DisplayName("VitalId Composite Key Tests")
class VitalIdTest {

    @Nested
    @DisplayName("VitalId 동등성 테스트")
    inner class EqualityTests {

        @Test
        @DisplayName("같은 필드를 가진 VitalId는 같아야 함")
        fun `should be equal when all fields are same`() {
            // Arrange
            val recordedAt = Instant.parse("2024-01-15T10:30:00Z")
            val vitalId1 = VitalId(
                patientId = "P001",
                recordedAt = recordedAt,
                vitalType = VitalType.HR
            )
            val vitalId2 = VitalId(
                patientId = "P001",
                recordedAt = recordedAt,
                vitalType = VitalType.HR
            )

            // Assert
            assertEquals(vitalId1, vitalId2)
        }

        @Test
        @DisplayName("patientId가 다르면 VitalId는 달라야 함")
        fun `should not be equal when patientId differs`() {
            // Arrange
            val recordedAt = Instant.parse("2024-01-15T10:30:00Z")
            val vitalId1 = VitalId(
                patientId = "P001",
                recordedAt = recordedAt,
                vitalType = VitalType.HR
            )
            val vitalId2 = VitalId(
                patientId = "P002",
                recordedAt = recordedAt,
                vitalType = VitalType.HR
            )

            // Assert
            assertNotEquals(vitalId1, vitalId2)
        }

        @Test
        @DisplayName("recordedAt이 다르면 VitalId는 달라야 함")
        fun `should not be equal when recordedAt differs`() {
            // Arrange
            val vitalId1 = VitalId(
                patientId = "P001",
                recordedAt = Instant.parse("2024-01-15T10:30:00Z"),
                vitalType = VitalType.HR
            )
            val vitalId2 = VitalId(
                patientId = "P001",
                recordedAt = Instant.parse("2024-01-15T10:31:00Z"),
                vitalType = VitalType.HR
            )

            // Assert
            assertNotEquals(vitalId1, vitalId2)
        }

        @Test
        @DisplayName("vitalType이 다르면 VitalId는 달라야 함")
        fun `should not be equal when vitalType differs`() {
            // Arrange
            val recordedAt = Instant.parse("2024-01-15T10:30:00Z")
            val vitalId1 = VitalId(
                patientId = "P001",
                recordedAt = recordedAt,
                vitalType = VitalType.HR
            )
            val vitalId2 = VitalId(
                patientId = "P001",
                recordedAt = recordedAt,
                vitalType = VitalType.SBP
            )

            // Assert
            assertNotEquals(vitalId1, vitalId2)
        }

        @Test
        @DisplayName("같은 필드를 가진 VitalId는 같은 hashCode를 가져야 함")
        fun `should have same hashCode when all fields are same`() {
            // Arrange
            val recordedAt = Instant.parse("2024-01-15T10:30:00Z")
            val vitalId1 = VitalId(
                patientId = "P001",
                recordedAt = recordedAt,
                vitalType = VitalType.HR
            )
            val vitalId2 = VitalId(
                patientId = "P001",
                recordedAt = recordedAt,
                vitalType = VitalType.HR
            )

            // Assert
            assertEquals(vitalId1.hashCode(), vitalId2.hashCode())
        }

        @Test
        @DisplayName("1 나노초 차이도 다른 VitalId로 처리되어야 함")
        fun `should handle nanosecond precision in recordedAt`() {
            // Arrange
            val vitalId1 = VitalId(
                patientId = "P001",
                recordedAt = Instant.ofEpochSecond(1000, 0),
                vitalType = VitalType.HR
            )
            val vitalId2 = VitalId(
                patientId = "P001",
                recordedAt = Instant.ofEpochSecond(1000, 1),
                vitalType = VitalType.HR
            )

            // Assert
            assertNotEquals(vitalId1, vitalId2)
        }
    }

    @Nested
    @DisplayName("VitalId 데이터 클래스 테스트")
    inner class DataClassTests {

        @Test
        @DisplayName("data class copy()가 올바르게 동작해야 함")
        fun `should copy with modified fields`() {
            // Arrange
            val original = VitalId(
                patientId = "P001",
                recordedAt = Instant.parse("2024-01-15T10:30:00Z"),
                vitalType = VitalType.HR
            )

            // Act
            val copied = original.copy(patientId = "P002")

            // Assert
            assertAll(
                { assertEquals("P002", copied.patientId) },
                { assertEquals(original.recordedAt, copied.recordedAt) },
                { assertEquals(original.vitalType, copied.vitalType) }
            )
        }

        @Test
        @DisplayName("component functions가 올바르게 동작해야 함")
        fun `should support destructuring`() {
            // Arrange
            val vitalId = VitalId(
                patientId = "P001",
                recordedAt = Instant.parse("2024-01-15T10:30:00Z"),
                vitalType = VitalType.HR
            )

            // Act
            val (patientId, recordedAt, vitalType) = vitalId

            // Assert
            assertAll(
                { assertEquals("P001", patientId) },
                { assertEquals(Instant.parse("2024-01-15T10:30:00Z"), recordedAt) },
                { assertEquals(VitalType.HR, vitalType) }
            )
        }
    }
}
