package com.aitrics.vital.domain.model

import jakarta.persistence.*
import java.time.Instant
import java.time.LocalDate

/**
 * Patient Entity (환자 엔티티)
 *
 * 환자의 기본 정보를 관리하는 도메인 엔티티입니다.
 * 낙관적 잠금(Optimistic Locking)을 통해 동시성 충돌을 방지합니다.
 *
 * @property patientId 환자 고유 식별자 (Primary Key)
 * @property name 환자 이름
 * @property gender 환자 성별 (M: 남성, F: 여성)
 * @property birthDate 환자 생년월일
 * @property version 낙관적 잠금을 위한 버전 필드
 * @property createdAt 생성 시각 (UTC)
 * @property updatedAt 수정 시각 (UTC)
 */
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
    /**
     * 환자 정보를 업데이트합니다.
     *
     * @param name 새로운 이름
     * @param gender 새로운 성별
     * @param birthDate 새로운 생년월일
     */
    fun update(name: String, gender: String, birthDate: LocalDate) {
        this.name = name
        this.gender = gender
        this.birthDate = birthDate
        this.updatedAt = Instant.now()
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Patient) return false
        return patientId == other.patientId
    }

    override fun hashCode(): Int = patientId.hashCode()

    override fun toString(): String =
        "Patient(patientId='$patientId', name='$name', gender='$gender', birthDate=$birthDate, version=$version)"
}
