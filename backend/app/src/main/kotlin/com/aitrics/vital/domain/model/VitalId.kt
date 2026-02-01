package com.aitrics.vital.domain.model

import jakarta.persistence.Column
import jakarta.persistence.Embeddable
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import java.io.Serializable
import java.time.Instant

/**
 * VitalId (활력징후 복합 식별자)
 *
 * 활력징후 데이터의 복합 기본키를 정의합니다.
 * 환자ID + 측정시각 + 활력징후 유형의 조합으로 유일성을 보장합니다.
 *
 * JPA @EmbeddedId 로 사용되며, Serializable을 구현해야 합니다.
 *
 * @property patientId 환자 고유 식별자
 * @property recordedAt 측정 시각 (UTC)
 * @property vitalType 활력징후 유형
 */
@Embeddable
data class VitalId(
    @Column(name = "patient_id", length = 20)
    val patientId: String,

    @Column(name = "recorded_at")
    val recordedAt: Instant,

    @Column(name = "vital_type", length = 10)
    @Enumerated(EnumType.STRING)
    val vitalType: VitalType
) : Serializable {
    companion object {
        private const val serialVersionUID = 1L
    }
}
