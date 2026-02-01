package com.aitrics.vital.application.service

import com.aitrics.vital.common.DomainError
import com.aitrics.vital.common.Result
import com.aitrics.vital.domain.model.RiskAssessment
import com.aitrics.vital.domain.model.TimeRange
import com.aitrics.vital.domain.model.Vital
import com.aitrics.vital.domain.model.VitalType
import com.aitrics.vital.domain.repository.PatientRepository
import com.aitrics.vital.domain.repository.VitalRepository
import com.aitrics.vital.domain.service.RiskEvaluator
import com.aitrics.vital.infrastructure.config.AppProperties
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.temporal.ChronoUnit

/**
 * InferenceService (추론 서비스)
 *
 * Application Service로서, 위험도 추론 유스케이스를 조정합니다.
 * 환자의 활력징후 데이터를 조회하고 Domain Service를 통해 위험도를 평가합니다.
 *
 * 책임:
 * - 환자 존재 여부 검증
 * - 시간 범위 계산 (설정된 time window 기준)
 * - Vital 데이터 조회 및 집계
 * - Domain Service 호출 및 결과 조합
 *
 * @property vitalRepository 활력징후 저장소
 * @property patientRepository 환자 저장소
 * @property riskEvaluator 위험도 평가 도메인 서비스
 * @property appProperties 애플리케이션 설정
 */
@Service
@Transactional(readOnly = true)
class InferenceService(
    private val vitalRepository: VitalRepository,
    private val patientRepository: PatientRepository,
    private val riskEvaluator: RiskEvaluator,
    private val appProperties: AppProperties
) {
    /**
     * 환자의 활력징후 기반 위험도를 평가합니다.
     *
     * 처리 흐름:
     * 1. 환자 존재 여부 확인
     * 2. 분석 시간 범위 계산 (현재 시각 기준 설정된 시간 전까지)
     * 3. 해당 기간의 Vital 데이터 조회
     * 4. Vital Type별 평균값 계산
     * 5. 위험도 규칙 평가
     * 6. 결과 구성 및 반환
     *
     * @param command 위험도 평가 명령 (환자 ID 포함)
     * @return 성공 시 RiskAssessment, 실패 시 DomainError
     */
    fun assessVitalRisk(command: AssessRiskCommand): Result<RiskAssessment> {
        // 1. 환자 존재 여부 확인
        if (!patientRepository.existsById(command.patientId)) {
            return Result.Failure(DomainError.Patient.NotFound(command.patientId))
        }

        // 2. 시간 범위 계산
        val to = Instant.now()
        val from = to.minus(appProperties.inference.timeWindowHours.toLong(), ChronoUnit.HOURS)
        val timeRange = TimeRange(from, to)

        // 3. Vital 데이터 조회
        val vitals = vitalRepository.findByPatientIdAndTimeRange(
            patientId = command.patientId,
            from = from,
            to = to
        )

        // 4. Vital Type별 평균값 계산
        val averages = vitals.calculateAveragesByType()

        // 5. Rule 평가
        val evaluationResult = riskEvaluator.evaluate(averages)

        // 6. 결과 구성
        return Result.Success(
            RiskAssessment(
                patientId = command.patientId,
                riskLevel = evaluationResult.riskLevel,
                triggeredRules = evaluationResult.triggeredRules,
                vitalAverages = averages,
                dataPointsAnalyzed = vitals.size,
                timeRange = timeRange
            )
        )
    }
}

/**
 * Vital 리스트를 VitalType별로 그룹화하여 평균값을 계산합니다.
 *
 * @return VitalType을 키로, 해당 유형의 평균값을 값으로 하는 맵
 *         데이터가 없는 유형은 맵에 포함되지 않음 (NaN 필터링)
 */
fun List<Vital>.calculateAveragesByType(): Map<VitalType, Double> =
    this.groupBy { it.id.vitalType }
        .mapValues { (_, vitals) ->
            vitals.map { it.value }.average()
        }
        .filterValues { !it.isNaN() }

/**
 * AssessRiskCommand (위험도 평가 명령)
 *
 * 위험도 평가 요청을 위한 Command 객체입니다.
 * CQRS 패턴에서 Command를 나타내며, 유스케이스 실행에 필요한 데이터를 캡슐화합니다.
 *
 * @property patientId 평가 대상 환자의 고유 식별자
 */
data class AssessRiskCommand(
    val patientId: String
)
