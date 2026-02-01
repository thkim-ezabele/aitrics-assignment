package com.aitrics.vital.domain.repository

import com.aitrics.vital.domain.model.Patient

/**
 * Patient Repository Interface (환자 저장소 인터페이스)
 *
 * 도메인 계층에서 정의하는 환자 저장소 인터페이스입니다.
 * 인프라스트럭처 계층에서 구현되며, DIP(의존성 역전 원칙)를 따릅니다.
 */
interface PatientRepository {
    /**
     * 환자 ID로 환자를 조회합니다.
     *
     * @param patientId 환자 고유 식별자
     * @return 환자 엔티티, 없으면 null
     */
    fun findById(patientId: String): Patient?

    /**
     * 환자를 저장합니다.
     * 새 환자인 경우 생성, 기존 환자인 경우 업데이트됩니다.
     *
     * @param patient 저장할 환자 엔티티
     * @return 저장된 환자 엔티티
     */
    fun save(patient: Patient): Patient

    /**
     * 환자 ID로 환자 존재 여부를 확인합니다.
     *
     * @param patientId 환자 고유 식별자
     * @return 존재하면 true, 없으면 false
     */
    fun existsById(patientId: String): Boolean
}
