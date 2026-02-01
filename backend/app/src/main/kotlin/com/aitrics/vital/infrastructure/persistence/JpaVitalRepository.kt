package com.aitrics.vital.infrastructure.persistence

import com.aitrics.vital.domain.model.Vital
import com.aitrics.vital.domain.model.VitalId
import com.aitrics.vital.domain.model.VitalType
import com.aitrics.vital.domain.repository.VitalRepository
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository
import java.time.Instant

/**
 * JpaVitalRepository (JPA 활력징후 저장소)
 *
 * VitalRepository 인터페이스의 JPA 구현체입니다.
 * Spring Data JPA의 SpringDataVitalRepository를 내부적으로 사용합니다.
 *
 * 이 계층화된 구조는:
 * 1. 도메인 계층이 인프라에 의존하지 않도록 DIP를 적용
 * 2. Spring Data JPA의 인터페이스를 도메인 인터페이스에 맞게 어댑팅
 */
@Repository
class JpaVitalRepository(
    private val springDataRepository: SpringDataVitalRepository
) : VitalRepository {

    override fun findById(id: VitalId): Vital? =
        springDataRepository.findById(id).orElse(null)

    override fun save(vital: Vital): Vital =
        springDataRepository.save(vital)

    override fun findByPatientIdAndTimeRange(
        patientId: String,
        from: Instant,
        to: Instant,
        vitalType: VitalType?
    ): List<Vital> {
        return if (vitalType != null) {
            springDataRepository.findByIdPatientIdAndIdRecordedAtBetweenAndIdVitalType(
                patientId = patientId,
                from = from,
                to = to,
                vitalType = vitalType
            )
        } else {
            springDataRepository.findByIdPatientIdAndIdRecordedAtBetween(
                patientId = patientId,
                from = from,
                to = to
            )
        }
    }
}

/**
 * Spring Data JPA Repository for Vital Entity
 *
 * Spring Data JPA의 쿼리 메서드 명명 규칙을 따릅니다.
 * EmbeddedId의 필드는 "Id" 접두사로 접근합니다.
 */
interface SpringDataVitalRepository : JpaRepository<Vital, VitalId> {

    /**
     * 환자ID와 시간 범위로 활력징후를 조회합니다.
     *
     * @param patientId 환자 고유 식별자
     * @param from 조회 시작 시각 (포함)
     * @param to 조회 종료 시각 (포함)
     * @return 조건에 맞는 활력징후 목록
     */
    fun findByIdPatientIdAndIdRecordedAtBetween(
        patientId: String,
        from: Instant,
        to: Instant
    ): List<Vital>

    /**
     * 환자ID, 시간 범위, 활력징후 유형으로 활력징후를 조회합니다.
     *
     * @param patientId 환자 고유 식별자
     * @param from 조회 시작 시각 (포함)
     * @param to 조회 종료 시각 (포함)
     * @param vitalType 활력징후 유형
     * @return 조건에 맞는 활력징후 목록
     */
    fun findByIdPatientIdAndIdRecordedAtBetweenAndIdVitalType(
        patientId: String,
        from: Instant,
        to: Instant,
        vitalType: VitalType
    ): List<Vital>

    /**
     * 환자ID로 활력징후를 시간 역순으로 조회합니다.
     * 최신 데이터를 먼저 가져올 때 사용합니다.
     *
     * @param patientId 환자 고유 식별자
     * @return 시간 역순으로 정렬된 활력징후 목록
     */
    @Query("SELECT v FROM Vital v WHERE v.id.patientId = :patientId ORDER BY v.id.recordedAt DESC")
    fun findByPatientIdOrderByRecordedAtDesc(@Param("patientId") patientId: String): List<Vital>
}
