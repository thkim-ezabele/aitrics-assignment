package com.aitrics.vital.application.service

import com.aitrics.vital.common.DomainError
import com.aitrics.vital.common.Result
import com.aitrics.vital.domain.model.Vital
import com.aitrics.vital.domain.model.VitalId
import com.aitrics.vital.domain.model.VitalType
import com.aitrics.vital.domain.repository.PatientRepository
import com.aitrics.vital.domain.repository.VitalRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

/**
 * VitalService (활력징후 서비스)
 *
 * 활력징후 데이터의 UPSERT 및 조회를 담당하는 애플리케이션 서비스입니다.
 *
 * UPSERT 전략:
 * - 새 데이터: INSERT with version = 1
 * - 기존 데이터: Optimistic Lock 검증 후 UPDATE
 *
 * Race Condition 방지:
 * - @Transactional로 트랜잭션 경계 설정
 * - @Version 필드를 통한 낙관적 잠금
 * - 버전 불일치 시 VersionMismatch 에러 반환
 */
@Service
@Transactional
class VitalService(
    private val vitalRepository: VitalRepository,
    private val patientRepository: PatientRepository
) {
    /**
     * 활력징후 데이터를 UPSERT합니다.
     *
     * INSERT 조건:
     * - 해당 patientId + recordedAt + vitalType 조합이 존재하지 않을 때
     *
     * UPDATE 조건:
     * - 해당 조합이 이미 존재하고, 요청의 version이 현재 version과 일치할 때
     *
     * @param command UPSERT 명령 객체
     * @return 성공 시 UpsertResult, 실패 시 DomainError
     */
    fun upsert(command: UpsertVitalCommand): Result<UpsertResult> {
        // 환자 존재 여부 확인
        if (!patientRepository.existsById(command.patientId)) {
            return Result.Failure(DomainError.Patient.NotFound(command.patientId))
        }

        val vitalId = VitalId(
            patientId = command.patientId,
            recordedAt = command.recordedAt,
            vitalType = command.vitalType
        )

        val existingVital = vitalRepository.findById(vitalId)

        return if (existingVital == null) {
            // INSERT: 새 데이터 저장 (version = 1)
            val newVital = Vital(
                id = vitalId,
                value = command.value,
                version = 1
            )
            val saved = vitalRepository.save(newVital)
            Result.Success(UpsertResult(saved, UpsertAction.CREATED))
        } else {
            // UPDATE: Optimistic Lock 검증
            if (existingVital.version != command.version) {
                return Result.Failure(DomainError.Concurrency.VersionMismatch(
                    entityType = "Vital",
                    entityId = "${command.patientId}/${command.recordedAt}/${command.vitalType}",
                    expectedVersion = command.version,
                    actualVersion = existingVital.version
                ))
            }

            existingVital.update(command.value)
            val saved = vitalRepository.save(existingVital)
            Result.Success(UpsertResult(saved, UpsertAction.UPDATED))
        }
    }

    /**
     * 특정 환자의 시간 범위 내 활력징후를 조회합니다.
     *
     * @param query 조회 쿼리 객체
     * @return 성공 시 활력징후 목록, 실패 시 DomainError
     */
    @Transactional(readOnly = true)
    fun findByPatientAndTimeRange(query: VitalQuery): Result<List<Vital>> {
        // 환자 존재 여부 확인
        if (!patientRepository.existsById(query.patientId)) {
            return Result.Failure(DomainError.Patient.NotFound(query.patientId))
        }

        val vitals = vitalRepository.findByPatientIdAndTimeRange(
            patientId = query.patientId,
            from = query.from,
            to = query.to,
            vitalType = query.vitalType
        )

        return Result.Success(vitals)
    }
}

/**
 * UPSERT 명령 객체
 *
 * @property patientId 환자 고유 식별자
 * @property recordedAt 측정 시각
 * @property vitalType 활력징후 유형
 * @property value 측정값
 * @property version 기대 버전 (UPDATE 시 낙관적 잠금 검증용)
 */
data class UpsertVitalCommand(
    val patientId: String,
    val recordedAt: Instant,
    val vitalType: VitalType,
    val value: Double,
    val version: Long
)

/**
 * 활력징후 조회 쿼리 객체
 *
 * @property patientId 환자 고유 식별자
 * @property from 조회 시작 시각
 * @property to 조회 종료 시각
 * @property vitalType 활력징후 유형 (선택)
 */
data class VitalQuery(
    val patientId: String,
    val from: Instant,
    val to: Instant,
    val vitalType: VitalType? = null
)

/**
 * UPSERT 결과 객체
 *
 * @property vital 저장된 활력징후 엔티티
 * @property action 수행된 액션 (CREATED 또는 UPDATED)
 */
data class UpsertResult(
    val vital: Vital,
    val action: UpsertAction
)

/**
 * UPSERT 액션 유형
 */
enum class UpsertAction {
    CREATED,
    UPDATED
}
