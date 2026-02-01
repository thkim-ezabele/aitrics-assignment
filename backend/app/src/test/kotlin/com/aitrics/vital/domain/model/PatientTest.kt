package com.aitrics.vital.domain.model

import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertAll
import java.time.Instant
import java.time.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue

/**
 * Patient 엔티티 단위 테스트
 *
 * 테스트 범위:
 * - 엔티티 생성 테스트
 * - update() 메서드 테스트
 * - equals/hashCode 테스트
 */
@DisplayName("Patient Entity Tests")
class PatientTest {

    @Nested
    @DisplayName("Patient 생성 테스트")
    inner class CreationTests {

        @Test
        @DisplayName("모든 필드가 올바르게 설정된 Patient 생성")
        fun `should create patient with all fields`() {
            // Arrange
            val patientId = "P001"
            val name = "홍길동"
            val gender = "M"
            val birthDate = LocalDate.of(1990, 1, 15)

            // Act
            val patient = Patient(
                patientId = patientId,
                name = name,
                gender = gender,
                birthDate = birthDate
            )

            // Assert
            assertAll(
                { assertEquals(patientId, patient.patientId) },
                { assertEquals(name, patient.name) },
                { assertEquals(gender, patient.gender) },
                { assertEquals(birthDate, patient.birthDate) },
                { assertEquals(0L, patient.version) }
            )
        }

        @Test
        @DisplayName("기본 version은 0이어야 함")
        fun `should have default version of 0`() {
            // Arrange & Act
            val patient = Patient(
                patientId = "P001",
                name = "홍길동",
                gender = "M",
                birthDate = LocalDate.of(1990, 1, 15)
            )

            // Assert
            assertEquals(0L, patient.version)
        }

        @Test
        @DisplayName("createdAt은 생성 시점에 자동 설정되어야 함")
        fun `should set createdAt automatically`() {
            // Arrange
            val beforeCreation = Instant.now()

            // Act
            val patient = Patient(
                patientId = "P001",
                name = "홍길동",
                gender = "M",
                birthDate = LocalDate.of(1990, 1, 15)
            )
            val afterCreation = Instant.now()

            // Assert
            assertTrue(patient.createdAt >= beforeCreation && patient.createdAt <= afterCreation)
        }
    }

    @Nested
    @DisplayName("Patient.update() 테스트")
    inner class UpdateTests {

        @Test
        @DisplayName("모든 필드를 올바르게 업데이트해야 함")
        fun `should update all mutable fields`() {
            // Arrange
            val patient = Patient(
                patientId = "P001",
                name = "홍길동",
                gender = "M",
                birthDate = LocalDate.of(1990, 1, 15)
            )
            val newName = "김철수"
            val newGender = "M"
            val newBirthDate = LocalDate.of(1985, 5, 20)

            // Act
            patient.update(name = newName, gender = newGender, birthDate = newBirthDate)

            // Assert
            assertAll(
                { assertEquals(newName, patient.name) },
                { assertEquals(newGender, patient.gender) },
                { assertEquals(newBirthDate, patient.birthDate) }
            )
        }

        @Test
        @DisplayName("update 시 updatedAt이 갱신되어야 함")
        fun `should update updatedAt when update is called`() {
            // Arrange
            val patient = Patient(
                patientId = "P001",
                name = "홍길동",
                gender = "M",
                birthDate = LocalDate.of(1990, 1, 15)
            )
            val originalUpdatedAt = patient.updatedAt

            // 시간 차이를 위해 약간 대기
            Thread.sleep(10)

            // Act
            patient.update(name = "김철수", gender = "M", birthDate = LocalDate.of(1985, 5, 20))

            // Assert
            assertTrue(patient.updatedAt > originalUpdatedAt)
        }

        @Test
        @DisplayName("patientId는 update로 변경되지 않아야 함 (불변)")
        fun `should not change patientId on update`() {
            // Arrange
            val originalId = "P001"
            val patient = Patient(
                patientId = originalId,
                name = "홍길동",
                gender = "M",
                birthDate = LocalDate.of(1990, 1, 15)
            )

            // Act
            patient.update(name = "김철수", gender = "F", birthDate = LocalDate.of(1995, 1, 1))

            // Assert
            assertEquals(originalId, patient.patientId)
        }
    }

    @Nested
    @DisplayName("equals/hashCode 테스트")
    inner class EqualsHashCodeTests {

        @Test
        @DisplayName("같은 patientId를 가진 Patient는 같아야 함")
        fun `should be equal when patientId is same`() {
            // Arrange
            val patient1 = Patient(
                patientId = "P001",
                name = "홍길동",
                gender = "M",
                birthDate = LocalDate.of(1990, 1, 15)
            )
            val patient2 = Patient(
                patientId = "P001",
                name = "김철수", // 다른 이름
                gender = "F",   // 다른 성별
                birthDate = LocalDate.of(1985, 5, 20) // 다른 생년월일
            )

            // Assert
            assertEquals(patient1, patient2)
        }

        @Test
        @DisplayName("다른 patientId를 가진 Patient는 다르게 처리되어야 함")
        fun `should not be equal when patientId is different`() {
            // Arrange
            val patient1 = Patient(
                patientId = "P001",
                name = "홍길동",
                gender = "M",
                birthDate = LocalDate.of(1990, 1, 15)
            )
            val patient2 = Patient(
                patientId = "P002",
                name = "홍길동",
                gender = "M",
                birthDate = LocalDate.of(1990, 1, 15)
            )

            // Assert
            assertNotEquals(patient1, patient2)
        }

        @Test
        @DisplayName("같은 patientId를 가진 Patient는 같은 hashCode를 가져야 함")
        fun `should have same hashCode when patientId is same`() {
            // Arrange
            val patient1 = Patient(
                patientId = "P001",
                name = "홍길동",
                gender = "M",
                birthDate = LocalDate.of(1990, 1, 15)
            )
            val patient2 = Patient(
                patientId = "P001",
                name = "다른이름",
                gender = "F",
                birthDate = LocalDate.of(1995, 1, 1)
            )

            // Assert
            assertEquals(patient1.hashCode(), patient2.hashCode())
        }

        @Test
        @DisplayName("자기 자신과는 항상 같아야 함 (reflexive)")
        fun `should be equal to itself`() {
            // Arrange
            val patient = Patient(
                patientId = "P001",
                name = "홍길동",
                gender = "M",
                birthDate = LocalDate.of(1990, 1, 15)
            )

            // Assert
            assertEquals(patient, patient)
        }

        @Test
        @DisplayName("null과는 같지 않아야 함")
        fun `should not be equal to null`() {
            // Arrange
            val patient = Patient(
                patientId = "P001",
                name = "홍길동",
                gender = "M",
                birthDate = LocalDate.of(1990, 1, 15)
            )

            // Assert
            assertNotEquals(patient, null)
        }

        @Test
        @DisplayName("다른 타입과는 같지 않아야 함")
        fun `should not be equal to different type`() {
            // Arrange
            val patient = Patient(
                patientId = "P001",
                name = "홍길동",
                gender = "M",
                birthDate = LocalDate.of(1990, 1, 15)
            )
            val notPatient = "P001"

            // Assert
            assertNotEquals(patient, notPatient)
        }
    }

    @Nested
    @DisplayName("toString 테스트")
    inner class ToStringTests {

        @Test
        @DisplayName("toString은 주요 필드를 포함해야 함")
        fun `should contain main fields in toString`() {
            // Arrange
            val patient = Patient(
                patientId = "P001",
                name = "홍길동",
                gender = "M",
                birthDate = LocalDate.of(1990, 1, 15)
            )

            // Act
            val result = patient.toString()

            // Assert
            assertAll(
                { assertTrue(result.contains("P001")) },
                { assertTrue(result.contains("홍길동")) },
                { assertTrue(result.contains("M")) },
                { assertTrue(result.contains("1990-01-15")) }
            )
        }
    }
}
