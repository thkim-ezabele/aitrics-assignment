package com.aitrics.vital.domain.model

import java.time.Instant

/**
 * RiskAssessment Value Object (위험도 평가 결과)
 *
 * 환자의 활력징후를 분석하여 도출된 위험도 평가 결과를 나타내는 값 객체입니다.
 * 불변(immutable) 객체로, 한 번 생성되면 변경되지 않습니다.
 *
 * @property patientId 평가 대상 환자의 고유 식별자
 * @property riskLevel 평가된 위험도 수준 (LOW, MEDIUM, HIGH)
 * @property triggeredRules 위험도 평가에서 트리거된 규칙 설명 목록
 * @property vitalAverages 분석 기간 동안의 활력징후 유형별 평균값
 * @property dataPointsAnalyzed 분석에 사용된 활력징후 데이터 포인트 수
 * @property timeRange 분석 대상 시간 범위
 * @property evaluatedAt 평가가 수행된 시각
 */
data class RiskAssessment(
    val patientId: String,
    val riskLevel: RiskLevel,
    val triggeredRules: List<String>,
    val vitalAverages: Map<VitalType, Double>,
    val dataPointsAnalyzed: Int,
    val timeRange: TimeRange,
    val evaluatedAt: Instant = Instant.now()
)

/**
 * TimeRange Value Object (시간 범위)
 *
 * 시작 시각과 종료 시각을 나타내는 값 객체입니다.
 * 위험도 평가의 분석 대상 기간을 정의하는 데 사용됩니다.
 *
 * @property from 시작 시각 (포함)
 * @property to 종료 시각 (포함)
 */
data class TimeRange(
    val from: Instant,
    val to: Instant
)
