package com.aitrics.vital.domain.service

import com.aitrics.vital.domain.model.RiskLevel
import com.aitrics.vital.domain.model.VitalType
import org.springframework.stereotype.Component

/**
 * RiskEvaluator (위험도 평가기)
 *
 * Domain Service로서, 활력징후 평균값을 기반으로 위험도를 평가합니다.
 * 주입받은 모든 RiskRule을 순회하며 트리거된 규칙의 수에 따라
 * 최종 위험도 수준을 결정합니다.
 *
 * 위험도 분류 기준:
 * - LOW: 트리거된 규칙 0개
 * - MEDIUM: 트리거된 규칙 1-2개
 * - HIGH: 트리거된 규칙 3개 이상
 *
 * @property rules 평가에 사용할 위험도 규칙 목록 (Spring에 의해 자동 주입)
 */
@Component
class RiskEvaluator(
    private val rules: List<RiskRule>
) {
    /**
     * 활력징후 평균값을 기반으로 위험도를 평가합니다.
     *
     * @param averages 활력징후 유형별 평균값 맵
     * @return 평가 결과 (위험도 수준 및 트리거된 규칙 목록)
     */
    fun evaluate(averages: Map<VitalType, Double>): RiskEvaluationResult {
        val triggeredRules = rules
            .filter { rule -> rule.evaluate(averages[rule.targetVitalType]) }
            .map { it.description }

        val riskLevel = when (triggeredRules.size) {
            0 -> RiskLevel.LOW
            in 1..2 -> RiskLevel.MEDIUM
            else -> RiskLevel.HIGH
        }

        return RiskEvaluationResult(riskLevel, triggeredRules)
    }
}

/**
 * RiskEvaluationResult (위험도 평가 결과)
 *
 * RiskEvaluator의 평가 결과를 담는 데이터 클래스입니다.
 *
 * @property riskLevel 평가된 위험도 수준
 * @property triggeredRules 트리거된 규칙의 설명 목록
 */
data class RiskEvaluationResult(
    val riskLevel: RiskLevel,
    val triggeredRules: List<String>
)
