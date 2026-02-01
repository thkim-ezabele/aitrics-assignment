package com.aitrics.vital.domain.repository

import com.aitrics.vital.domain.model.Vital
import com.aitrics.vital.domain.model.VitalId
import com.aitrics.vital.domain.model.VitalType
import java.time.Instant

/**
 * Vital Repository Interface (활력징후 저장소 인터페이스)
 *
 * 도메인 계층에서 정의하는 활력징후 저장소 인터페이스입니다.
 * 인프라스트럭처 계층에서 구현되며, DIP(의존성 역전 원칙)를 따릅니다.
 */
interface VitalRepository {
    /**
     * 복합 ID로 활력징후를 조회합니다.
     *
     * @param id 복합 식별자 (patientId + recordedAt + vitalType)
     * @return 활력징후 엔티티, 없으면 null
     */
    fun findById(id: VitalId): Vital?

    /**
     * 활력징후를 저장합니다.
     * 새 데이터인 경우 생성, 기존 데이터인 경우 업데이트됩니다.
     *
     * @param vital 저장할 활력징후 엔티티
     * @return 저장된 활력징후 엔티티
     */
    fun save(vital: Vital): Vital

    /**
     * 특정 환자의 시간 범위 내 활력징후를 조회합니다.
     *
     * @param patientId 환자 고유 식별자
     * @param from 조회 시작 시각 (포함)
     * @param to 조회 종료 시각 (포함)
     * @param vitalType 활력징후 유형 (선택, null이면 모든 유형)
     * @return 조건에 맞는 활력징후 목록
     */
    fun findByPatientIdAndTimeRange(
        patientId: String,
        from: Instant,
        to: Instant,
        vitalType: VitalType? = null
    ): List<Vital>
}
