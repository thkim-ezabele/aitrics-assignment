package com.aitrics.vital.domain.model

/**
 * VitalType Enum (활력징후 유형)
 *
 * 시스템에서 지원하는 활력징후 유형을 정의합니다.
 * 각 유형은 고유한 측정 단위와 정상 범위를 가집니다.
 */
enum class VitalType {
    HR,    // 심박수 (Heart Rate) - bpm
    RR,    // 호흡수 (Respiratory Rate) - breaths/min
    SBP,   // 수축기 혈압 (Systolic Blood Pressure) - mmHg
    DBP,   // 이완기 혈압 (Diastolic Blood Pressure) - mmHg
    SpO2,  // 산소포화도 (Oxygen Saturation) - %
    BT     // 체온 (Body Temperature) - Celsius
}
