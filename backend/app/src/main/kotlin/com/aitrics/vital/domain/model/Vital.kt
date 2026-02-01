package com.aitrics.vital.domain.model

import jakarta.persistence.*
import java.time.Instant

/**
 * Vital Entity (활력징후 엔티티)
 *
 * 환자의 활력징후 측정 데이터를 나타내는 도메인 엔티티입니다.
 * 복합 기본키(VitalId)를 사용하여 환자별, 시간별, 유형별 고유성을 보장합니다.
 *
 * Optimistic Locking:
 * - @Version 어노테이션을 통해 낙관적 잠금을 구현합니다.
 * - 동시 수정 시 ObjectOptimisticLockingFailureException이 발생합니다.
 *
 * @property id 복합 식별자 (patientId + recordedAt + vitalType)
 * @property value 측정값
 * @property version 낙관적 잠금을 위한 버전 필드
 * @property createdAt 레코드 생성 시각
 * @property updatedAt 레코드 최종 수정 시각
 */
@Entity
@Table(name = "vitals")
class Vital(
    @EmbeddedId
    val id: VitalId,

    @Column(name = "value", nullable = false)
    var value: Double,

    @Version
    @Column(name = "version", nullable = false)
    val version: Long = 1,

    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = Instant.now(),

    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now()
) {
    /**
     * 활력징후 값을 업데이트합니다.
     * updatedAt 필드도 함께 갱신됩니다.
     *
     * @param newValue 새로운 측정값
     */
    fun update(newValue: Double) {
        this.value = newValue
        this.updatedAt = Instant.now()
    }
}
