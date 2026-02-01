package com.aitrics.vital.infrastructure.persistence

import com.aitrics.vital.domain.model.Patient
import com.aitrics.vital.domain.repository.PatientRepository
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

/**
 * JPA Patient Repository Implementation (JPA 환자 저장소 구현체)
 *
 * 도메인 계층의 PatientRepository 인터페이스를 구현하는 인프라스트럭처 계층 클래스입니다.
 * Spring Data JPA를 사용하여 실제 데이터베이스 작업을 수행합니다.
 *
 * @property springDataRepository Spring Data JPA 리포지토리 (DI)
 */
@Repository
class JpaPatientRepository(
    private val springDataRepository: SpringDataPatientRepository
) : PatientRepository {

    override fun findById(patientId: String): Patient? =
        springDataRepository.findById(patientId).orElse(null)

    override fun save(patient: Patient): Patient =
        springDataRepository.save(patient)

    override fun existsById(patientId: String): Boolean =
        springDataRepository.existsById(patientId)
}

/**
 * Spring Data JPA Repository for Patient Entity
 *
 * Spring Data JPA가 자동으로 구현을 생성합니다.
 * 기본 CRUD 작업과 함께 JPA 쿼리 메서드를 지원합니다.
 */
interface SpringDataPatientRepository : JpaRepository<Patient, String>
