package com.aitrics.vital.api.controller

import com.aitrics.vital.api.dto.UpsertVitalRequest
import com.aitrics.vital.api.dto.UpsertVitalResponse
import com.aitrics.vital.api.dto.VitalItem
import com.aitrics.vital.api.dto.VitalResponse
import com.aitrics.vital.api.exception.ErrorResponse
import com.aitrics.vital.application.service.UpsertAction
import com.aitrics.vital.application.service.UpsertVitalCommand
import com.aitrics.vital.application.service.VitalQuery
import com.aitrics.vital.application.service.VitalService
import com.aitrics.vital.common.Result
import com.aitrics.vital.common.toException
import com.aitrics.vital.domain.model.VitalType
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.ArraySchema
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import java.time.Instant

/**
 * VitalController (활력징후 컨트롤러)
 *
 * 활력징후 데이터의 UPSERT 및 조회 API를 제공합니다.
 *
 * API Endpoints:
 * - POST /api/v1/vitals - 활력징후 UPSERT
 * - GET /api/v1/patients/{patientId}/vitals - 환자별 활력징후 조회
 */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Vital", description = "활력징후 데이터 API - Vital Signs 데이터의 UPSERT 및 조회 기능을 제공합니다.")
class VitalController(
    private val vitalService: VitalService
) {
    /**
     * 활력징후 데이터를 UPSERT합니다.
     *
     * 동일한 환자ID + 측정시각 + 활력징후 유형 조합이:
     * - 존재하지 않으면: 새로 생성 (HTTP 201 Created)
     * - 존재하면: 업데이트 (HTTP 200 OK)
     *
     * @param request UPSERT 요청 DTO
     * @return UPSERT 결과 응답
     */
    @PostMapping("/vitals")
    @Operation(
        summary = "Vital 데이터 UPSERT",
        description = """
            활력징후 데이터를 생성하거나 업데이트합니다.

            **복합키 구성:**
            - patient_id: 환자 고유 식별자
            - recorded_at: 측정 시각 (ISO 8601 UTC 형식)
            - vital_type: 활력징후 유형 (HR, RR, SBP, DBP, SpO2, BT)

            **UPSERT 동작:**
            - 복합키가 존재하지 않으면: 새로 생성 (HTTP 201 Created, action: "CREATED")
            - 복합키가 이미 존재하면: 값 업데이트 (HTTP 200 OK, action: "UPDATED")

            **낙관적 잠금:**
            - 새 데이터 생성 시: version = 0 또는 1 전송
            - 기존 데이터 수정 시: 현재 version 값을 전송해야 함
            - version 불일치 시 409 Conflict 반환
        """
    )
    @ApiResponses(value = [
        ApiResponse(
            responseCode = "201",
            description = "새 Vital 데이터 생성 성공",
            content = [Content(schema = Schema(implementation = UpsertVitalResponse::class))]
        ),
        ApiResponse(
            responseCode = "200",
            description = "기존 Vital 데이터 수정 성공",
            content = [Content(schema = Schema(implementation = UpsertVitalResponse::class))]
        ),
        ApiResponse(
            responseCode = "400",
            description = "잘못된 요청 (유효성 검증 실패)",
            content = [Content(schema = Schema(implementation = ErrorResponse::class))]
        ),
        ApiResponse(
            responseCode = "401",
            description = "인증 실패 - Bearer Token 필요",
            content = [Content(schema = Schema(implementation = ErrorResponse::class))]
        ),
        ApiResponse(
            responseCode = "409",
            description = "버전 충돌 - 다른 요청이 먼저 수정함",
            content = [Content(schema = Schema(implementation = ErrorResponse::class))]
        )
    ])
    fun upsert(@Valid @RequestBody request: UpsertVitalRequest): ResponseEntity<UpsertVitalResponse> {
        val command = UpsertVitalCommand(
            patientId = request.patientId,
            recordedAt = request.recordedAt,
            vitalType = request.vitalType,
            value = request.value,
            version = request.version
        )

        return when (val result = vitalService.upsert(command)) {
            is Result.Success -> {
                val data = result.data
                val status = if (data.action == UpsertAction.CREATED) {
                    HttpStatus.CREATED
                } else {
                    HttpStatus.OK
                }

                ResponseEntity.status(status).body(
                    UpsertVitalResponse(
                        patientId = data.vital.id.patientId,
                        recordedAt = data.vital.id.recordedAt,
                        vitalType = data.vital.id.vitalType,
                        value = data.vital.value,
                        version = data.vital.version,
                        action = data.action.name
                    )
                )
            }
            is Result.Failure -> throw result.error.toException()
        }
    }

    /**
     * 특정 환자의 시간 범위 내 활력징후를 조회합니다.
     *
     * @param patientId 환자 고유 식별자
     * @param from 조회 시작 시각 (ISO 8601 형식)
     * @param to 조회 종료 시각 (ISO 8601 형식)
     * @param vitalType 활력징후 유형 (선택, 미지정 시 모든 유형 조회)
     * @return 활력징후 유형별로 그룹화된 응답 목록
     */
    @GetMapping("/patients/{patientId}/vitals")
    @Operation(
        summary = "환자별 Vital 데이터 조회",
        description = """
            특정 환자의 활력징후 데이터를 시간 범위로 조회합니다.

            **필수 파라미터:**
            - patientId: 환자 고유 식별자 (Path)
            - from: 조회 시작 시각 (ISO 8601 UTC, 예: 2024-01-15T00:00:00Z)
            - to: 조회 종료 시각 (ISO 8601 UTC, 예: 2024-01-15T23:59:59Z)

            **선택 파라미터:**
            - vital_type: 특정 활력징후 유형만 조회 (HR, RR, SBP, DBP, SpO2, BT)
              - 미지정 시 모든 유형의 데이터가 반환됩니다.

            **응답 형식:**
            - 활력징후 유형별로 그룹화된 배열로 반환됩니다.
            - 각 유형에 대해 시간순으로 정렬된 측정 데이터 목록이 포함됩니다.
        """
    )
    @ApiResponses(value = [
        ApiResponse(
            responseCode = "200",
            description = "조회 성공",
            content = [Content(array = ArraySchema(schema = Schema(implementation = VitalResponse::class)))]
        ),
        ApiResponse(
            responseCode = "400",
            description = "잘못된 요청 (날짜 형식 오류 등)",
            content = [Content(schema = Schema(implementation = ErrorResponse::class))]
        ),
        ApiResponse(
            responseCode = "401",
            description = "인증 실패",
            content = [Content(schema = Schema(implementation = ErrorResponse::class))]
        )
    ])
    fun findVitals(
        @Parameter(description = "환자 ID", example = "P001")
        @PathVariable patientId: String,
        @Parameter(description = "조회 시작 시각 (ISO 8601 UTC)", example = "2024-01-15T00:00:00Z")
        @RequestParam from: Instant,
        @Parameter(description = "조회 종료 시각 (ISO 8601 UTC)", example = "2024-01-15T23:59:59Z")
        @RequestParam to: Instant,
        @Parameter(description = "활력징후 유형 (미지정 시 전체 조회)", example = "HR")
        @RequestParam(name = "vital_type", required = false) vitalType: VitalType?
    ): ResponseEntity<List<VitalResponse>> {
        val query = VitalQuery(
            patientId = patientId,
            from = from,
            to = to,
            vitalType = vitalType
        )

        return when (val result = vitalService.findByPatientAndTimeRange(query)) {
            is Result.Success -> {
                // 활력징후 유형별로 그룹화
                val grouped = result.data.groupBy { it.id.vitalType }
                val responses = grouped.map { (type, vitals) ->
                    VitalResponse(
                        patientId = patientId,
                        vitalType = type,
                        items = vitals.map { vital ->
                            VitalItem(
                                recordedAt = vital.id.recordedAt,
                                value = vital.value,
                                version = vital.version
                            )
                        }
                    )
                }
                ResponseEntity.ok(responses)
            }
            is Result.Failure -> throw result.error.toException()
        }
    }
}
