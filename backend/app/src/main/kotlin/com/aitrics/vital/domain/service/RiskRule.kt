package com.aitrics.vital.domain.service

import com.aitrics.vital.domain.model.VitalType
import org.springframework.stereotype.Component

/**
 * RiskRule Interface (위험도 규칙 인터페이스)
 *
 * Strategy Pattern을 적용한 위험도 평가 규칙 인터페이스입니다.
 * 각 구현체는 특정 활력징후 유형에 대한 위험 조건을 정의합니다.
 *
 * 새로운 위험 규칙을 추가하려면:
 * 1. 이 인터페이스를 구현하는 클래스를 생성
 * 2. @Component 어노테이션을 추가하여 Spring Bean으로 등록
 * 3. RiskEvaluator가 자동으로 새 규칙을 주입받아 사용
 */
interface RiskRule {
    /**
     * 규칙에 대한 설명 (예: "HR > 120")
     */
    val description: String

    /**
     * 이 규칙이 평가하는 활력징후 유형
     */
    val targetVitalType: VitalType

    /**
     * 주어진 평균값에 대해 규칙을 평가합니다.
     *
     * @param average 활력징후의 평균값, 데이터가 없으면 null
     * @return 규칙이 트리거되면 true, 아니면 false
     */
    fun evaluate(average: Double?): Boolean
}

/**
 * HighHeartRateRule (고심박수 규칙)
 *
 * 심박수가 120 bpm을 초과하면 위험으로 판단합니다.
 * 빈맥(Tachycardia) 상태를 감지합니다.
 */
@Component
class HighHeartRateRule : RiskRule {
    override val description = "HR > 120"
    override val targetVitalType = VitalType.HR

    override fun evaluate(average: Double?): Boolean =
        average?.let { it > 120 } ?: false
}

/**
 * LowBloodPressureRule (저혈압 규칙)
 *
 * 수축기 혈압이 90 mmHg 미만이면 위험으로 판단합니다.
 * 저혈압(Hypotension) 상태를 감지합니다.
 */
@Component
class LowBloodPressureRule : RiskRule {
    override val description = "SBP < 90"
    override val targetVitalType = VitalType.SBP

    override fun evaluate(average: Double?): Boolean =
        average?.let { it < 90 } ?: false
}

/**
 * LowOxygenSaturationRule (저산소포화도 규칙)
 *
 * 산소포화도가 90% 미만이면 위험으로 판단합니다.
 * 저산소증(Hypoxemia) 상태를 감지합니다.
 */
@Component
class LowOxygenSaturationRule : RiskRule {
    override val description = "SpO2 < 90"
    override val targetVitalType = VitalType.SpO2

    override fun evaluate(average: Double?): Boolean =
        average?.let { it < 90 } ?: false
}
