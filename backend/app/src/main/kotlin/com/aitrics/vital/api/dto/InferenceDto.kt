package com.aitrics.vital.api.dto

import com.aitrics.vital.domain.model.RiskLevel
import com.fasterxml.jackson.annotation.JsonProperty
import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.NotBlank
import java.time.Instant

/**
 * AssessRiskRequest (위험도 평가 요청 DTO)
 *
 * 위험도 평가 API 요청을 위한 DTO입니다.
 * JSON 요청 본문을 역직렬화하여 컨트롤러에서 사용합니다.
 *
 * @property patientId 평가 대상 환자의 고유 식별자 (필수)
 */
@Schema(description = "위험도 평가 요청")
data class AssessRiskRequest(
    @field:NotBlank(message = "patient_id is required")
    @field:Schema(description = "위험도를 평가할 환자 ID", example = "P001", required = true)
    @JsonProperty("patient_id")
    val patientId: String
)

/**
 * RiskAssessmentResponse (위험도 평가 응답 DTO)
 *
 * 위험도 평가 결과를 API 응답으로 반환하기 위한 DTO입니다.
 * 도메인 모델(RiskAssessment)을 API 계층의 표현으로 변환합니다.
 *
 * @property patientId 평가 대상 환자의 고유 식별자
 * @property riskLevel 평가된 위험도 수준 (LOW, MEDIUM, HIGH)
 * @property triggeredRules 트리거된 위험 규칙 설명 목록
 * @property vitalAverages 분석 기간 동안의 활력징후 유형별 평균값
 * @property dataPointsAnalyzed 분석에 사용된 데이터 포인트 수
 * @property timeRange 분석 대상 시간 범위
 * @property evaluatedAt 평가가 수행된 시각 (ISO 8601 형식)
 */
@Schema(description = "위험도 평가 응답")
data class RiskAssessmentResponse(
    @Schema(description = "평가 대상 환자 ID", example = "P001")
    @JsonProperty("patient_id")
    val patientId: String,

    @Schema(
        description = "위험도 등급 (LOW: 정상, MEDIUM: 주의, HIGH: 위험)",
        example = "MEDIUM",
        allowableValues = ["LOW", "MEDIUM", "HIGH"]
    )
    @JsonProperty("risk_level")
    val riskLevel: RiskLevel,

    @Schema(
        description = "트리거된 위험 규칙 목록",
        example = "[\"HR > 120\", \"SpO2 < 90\"]"
    )
    @JsonProperty("triggered_rules")
    val triggeredRules: List<String>,

    @Schema(
        description = "Vital 유형별 평균값",
        example = "{\"HR\": 125.5, \"SBP\": 120.0, \"SpO2\": 88.0}"
    )
    @JsonProperty("vital_averages")
    val vitalAverages: Map<String, Double>,

    @Schema(description = "분석에 사용된 데이터 포인트 수", example = "48")
    @JsonProperty("data_points_analyzed")
    val dataPointsAnalyzed: Int,

    @Schema(description = "분석에 사용된 시간 범위")
    @JsonProperty("time_range")
    val timeRange: TimeRangeResponse,

    @Schema(description = "평가 수행 시각 (ISO 8601 UTC)", example = "2024-01-15T12:00:00Z")
    @JsonProperty("evaluated_at")
    val evaluatedAt: Instant
)

/**
 * TimeRangeResponse (시간 범위 응답 DTO)
 *
 * 분석 대상 시간 범위를 API 응답으로 반환하기 위한 DTO입니다.
 *
 * @property from 시작 시각 (ISO 8601 형식)
 * @property to 종료 시각 (ISO 8601 형식)
 */
@Schema(description = "시간 범위")
data class TimeRangeResponse(
    @Schema(description = "시작 시각 (ISO 8601 UTC)", example = "2024-01-14T12:00:00Z")
    val from: Instant,

    @Schema(description = "종료 시각 (ISO 8601 UTC)", example = "2024-01-15T12:00:00Z")
    val to: Instant
)
