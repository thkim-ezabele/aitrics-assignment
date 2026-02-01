package com.aitrics.vital.api.controller

import com.aitrics.vital.api.dto.AssessRiskRequest
import com.aitrics.vital.api.dto.RiskAssessmentResponse
import com.aitrics.vital.api.dto.TimeRangeResponse
import com.aitrics.vital.api.exception.ErrorResponse
import com.aitrics.vital.application.service.AssessRiskCommand
import com.aitrics.vital.application.service.InferenceService
import com.aitrics.vital.common.Result
import com.aitrics.vital.common.toException
import com.aitrics.vital.domain.model.RiskAssessment
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

/**
 * InferenceController (추론 컨트롤러)
 *
 * 위험도 추론 관련 REST API 엔드포인트를 제공합니다.
 *
 * 제공 API:
 * - POST /api/v1/inference/vital-risk : 환자의 활력징후 기반 위험도 평가
 *
 * @property inferenceService 추론 서비스
 */
@RestController
@RequestMapping("/api/v1/inference")
@Tag(name = "Inference", description = "위험도 추론 API - Rule 기반 환자 위험도 스코어링을 제공합니다.")
class InferenceController(
    private val inferenceService: InferenceService
) {
    /**
     * 환자의 활력징후 기반 위험도를 평가합니다.
     *
     * 설정된 시간 범위(기본 24시간) 동안의 활력징후 데이터를 분석하여
     * 환자의 위험도 수준을 LOW, MEDIUM, HIGH 중 하나로 평가합니다.
     *
     * Request Body:
     * ```json
     * {
     *   "patient_id": "P001"
     * }
     * ```
     *
     * Response Body:
     * ```json
     * {
     *   "patient_id": "P001",
     *   "risk_level": "MEDIUM",
     *   "triggered_rules": ["HR > 120"],
     *   "vital_averages": {"HR": 125.5, "SBP": 120.0},
     *   "data_points_analyzed": 48,
     *   "time_range": {
     *     "from": "2024-01-01T00:00:00Z",
     *     "to": "2024-01-02T00:00:00Z"
     *   },
     *   "evaluated_at": "2024-01-02T00:00:00Z"
     * }
     * ```
     *
     * @param request 위험도 평가 요청 (환자 ID 포함)
     * @return 위험도 평가 결과
     * @throws NotFoundException 환자를 찾을 수 없는 경우 (404)
     */
    @PostMapping("/vital-risk")
    @Operation(
        summary = "환자 위험도 스코어링",
        description = """
            환자의 활력징후 데이터를 기반으로 위험도를 평가합니다.

            **적용 규칙 (Rules):**
            1. HR > 120 (심박수 120 초과): 빈맥 위험
            2. SBP < 90 (수축기 혈압 90 미만): 저혈압 위험
            3. SpO2 < 90 (산소포화도 90% 미만): 저산소증 위험

            **위험도 등급:**
            - LOW: 트리거된 규칙 없음 (정상)
            - MEDIUM: 1개 규칙 트리거 (주의 필요)
            - HIGH: 2개 이상 규칙 트리거 (위험)

            **분석 시간 범위:**
            - 기본적으로 현재 시각 기준 최근 24시간의 데이터를 분석합니다.
            - time_range 필드에서 실제 분석에 사용된 시간 범위를 확인할 수 있습니다.

            **응답 데이터:**
            - vital_averages: 분석 기간 동안의 각 활력징후 평균값
            - data_points_analyzed: 분석에 사용된 총 데이터 포인트 수
            - triggered_rules: 트리거된 위험 규칙 설명 목록
        """
    )
    @ApiResponses(value = [
        ApiResponse(
            responseCode = "200",
            description = "위험도 평가 성공",
            content = [Content(schema = Schema(implementation = RiskAssessmentResponse::class))]
        ),
        ApiResponse(
            responseCode = "400",
            description = "잘못된 요청",
            content = [Content(schema = Schema(implementation = ErrorResponse::class))]
        ),
        ApiResponse(
            responseCode = "401",
            description = "인증 실패",
            content = [Content(schema = Schema(implementation = ErrorResponse::class))]
        ),
        ApiResponse(
            responseCode = "404",
            description = "환자를 찾을 수 없음",
            content = [Content(schema = Schema(implementation = ErrorResponse::class))]
        )
    ])
    fun assessVitalRisk(
        @Valid @RequestBody request: AssessRiskRequest
    ): ResponseEntity<RiskAssessmentResponse> {
        val command = AssessRiskCommand(request.patientId)

        return when (val result = inferenceService.assessVitalRisk(command)) {
            is Result.Success -> ResponseEntity.ok(result.data.toResponse())
            is Result.Failure -> throw result.error.toException()
        }
    }
}

/**
 * RiskAssessment 도메인 모델을 RiskAssessmentResponse DTO로 변환합니다.
 *
 * @return API 응답용 DTO
 */
fun RiskAssessment.toResponse() = RiskAssessmentResponse(
    patientId = this.patientId,
    riskLevel = this.riskLevel,
    triggeredRules = this.triggeredRules,
    vitalAverages = this.vitalAverages.mapKeys { it.key.name },
    dataPointsAnalyzed = this.dataPointsAnalyzed,
    timeRange = TimeRangeResponse(this.timeRange.from, this.timeRange.to),
    evaluatedAt = this.evaluatedAt
)
