package com.aitrics.vital.domain.model

/**
 * RiskLevel Enum (위험도 수준)
 *
 * 환자의 활력징후 기반 위험도를 나타내는 열거형입니다.
 * Rule 평가 결과에 따라 LOW, MEDIUM, HIGH 중 하나로 분류됩니다.
 *
 * 분류 기준:
 * - LOW: 트리거된 규칙 0개
 * - MEDIUM: 트리거된 규칙 1-2개
 * - HIGH: 트리거된 규칙 3개 이상
 */
enum class RiskLevel {
    LOW,
    MEDIUM,
    HIGH
}
