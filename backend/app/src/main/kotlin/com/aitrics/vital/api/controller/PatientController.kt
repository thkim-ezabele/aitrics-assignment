package com.aitrics.vital.api.controller

import com.aitrics.vital.api.dto.PatientResponse
import com.aitrics.vital.api.dto.RegisterPatientRequest
import com.aitrics.vital.api.dto.UpdatePatientRequest
import com.aitrics.vital.api.exception.ErrorResponse
import com.aitrics.vital.application.service.PatientService
import com.aitrics.vital.application.service.RegisterPatientCommand
import com.aitrics.vital.application.service.UpdatePatientCommand
import com.aitrics.vital.common.Result
import com.aitrics.vital.common.toException
import com.aitrics.vital.domain.model.Patient
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

/**
 * Patient REST Controller (환자 REST 컨트롤러)
 *
 * 환자 관리 API 엔드포인트를 제공합니다.
 * RESTful 설계 원칙을 따르며, 적절한 HTTP 상태 코드를 반환합니다.
 *
 * @property patientService 환자 애플리케이션 서비스 (DI)
 */
@RestController
@RequestMapping("/api/v1/patients")
@Tag(name = "Patient", description = "환자 관리 API - 환자 등록, 조회, 수정 기능을 제공합니다.")
class PatientController(
    private val patientService: PatientService
) {
    private val logger = LoggerFactory.getLogger(PatientController::class.java)

    /**
     * 새 환자를 등록합니다.
     *
     * POST /api/v1/patients
     *
     * @param request 환자 등록 요청 DTO
     * @return 201 Created with 등록된 환자 정보
     * @throws ConflictException 환자가 이미 존재하는 경우 (409)
     */
    @PostMapping
    @Operation(
        summary = "환자 등록",
        description = """
            새로운 환자를 시스템에 등록합니다.

            - patient_id는 고유해야 하며, 이미 존재하는 경우 409 Conflict가 반환됩니다.
            - gender는 'M'(남성) 또는 'F'(여성)만 허용됩니다.
            - 등록 성공 시 version이 0으로 설정됩니다.
        """
    )
    @ApiResponses(value = [
        ApiResponse(
            responseCode = "201",
            description = "환자 등록 성공",
            content = [Content(schema = Schema(implementation = PatientResponse::class))]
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
            description = "이미 존재하는 환자 ID",
            content = [Content(schema = Schema(implementation = ErrorResponse::class))]
        )
    ])
    fun register(@Valid @RequestBody request: RegisterPatientRequest): ResponseEntity<PatientResponse> {
        logger.debug("POST /api/v1/patients - Registering patient: {}", request.patientId)

        val command = RegisterPatientCommand(
            patientId = request.patientId,
            name = request.name,
            gender = request.gender,
            birthDate = request.birthDate
        )

        return when (val result = patientService.register(command)) {
            is Result.Success -> {
                logger.info("Patient registered successfully: {}", result.data.patientId)
                ResponseEntity
                    .status(HttpStatus.CREATED)
                    .body(result.data.toResponse())
            }
            is Result.Failure -> throw result.error.toException()
        }
    }

    /**
     * 환자 정보를 업데이트합니다.
     *
     * PUT /api/v1/patients/{patientId}
     *
     * @param patientId 환자 고유 식별자
     * @param request 환자 업데이트 요청 DTO
     * @return 200 OK with 업데이트된 환자 정보
     * @throws NotFoundException 환자를 찾을 수 없는 경우 (404)
     * @throws ConflictException 버전 충돌이 발생한 경우 (409)
     */
    @PutMapping("/{patientId}")
    @Operation(
        summary = "환자 정보 수정",
        description = """
            기존 환자의 정보를 수정합니다.

            **Optimistic Lock (낙관적 잠금) 적용:**
            - 요청 시 현재 version 값을 함께 전송해야 합니다.
            - 서버의 version과 일치하면 수정이 수행되고 version이 1 증가합니다.
            - version이 불일치하면 409 Conflict가 반환됩니다 (다른 사용자가 먼저 수정함).

            **사용 예시:**
            1. GET으로 환자 정보 조회 (version: 0)
            2. PUT으로 수정 요청 (version: 0 전송)
            3. 성공 시 응답의 version: 1
        """
    )
    @ApiResponses(value = [
        ApiResponse(
            responseCode = "200",
            description = "수정 성공",
            content = [Content(schema = Schema(implementation = PatientResponse::class))]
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
        ),
        ApiResponse(
            responseCode = "409",
            description = "버전 충돌 - 다른 사용자가 먼저 수정함",
            content = [Content(schema = Schema(implementation = ErrorResponse::class))]
        )
    ])
    fun update(
        @Parameter(description = "환자 ID", example = "P001")
        @PathVariable patientId: String,
        @Valid @RequestBody request: UpdatePatientRequest
    ): ResponseEntity<PatientResponse> {
        logger.debug("PUT /api/v1/patients/{} - Updating patient", patientId)

        val command = UpdatePatientCommand(
            patientId = patientId,
            name = request.name,
            gender = request.gender,
            birthDate = request.birthDate,
            version = request.version
        )

        return when (val result = patientService.update(command)) {
            is Result.Success -> {
                logger.info("Patient updated successfully: {}", result.data.patientId)
                ResponseEntity.ok(result.data.toResponse())
            }
            is Result.Failure -> throw result.error.toException()
        }
    }

    /**
     * 환자 정보를 조회합니다.
     *
     * GET /api/v1/patients/{patientId}
     *
     * @param patientId 환자 고유 식별자
     * @return 200 OK with 환자 정보
     * @throws NotFoundException 환자를 찾을 수 없는 경우 (404)
     */
    @GetMapping("/{patientId}")
    @Operation(
        summary = "환자 조회",
        description = "환자 ID로 환자 정보를 조회합니다."
    )
    @ApiResponses(value = [
        ApiResponse(
            responseCode = "200",
            description = "조회 성공",
            content = [Content(schema = Schema(implementation = PatientResponse::class))]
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
    fun findById(
        @Parameter(description = "환자 ID", example = "P001")
        @PathVariable patientId: String
    ): ResponseEntity<PatientResponse> {
        logger.debug("GET /api/v1/patients/{} - Finding patient", patientId)

        return when (val result = patientService.findById(patientId)) {
            is Result.Success -> {
                ResponseEntity.ok(result.data.toResponse())
            }
            is Result.Failure -> throw result.error.toException()
        }
    }
}

/**
 * Patient 엔티티를 PatientResponse DTO로 변환합니다.
 *
 * @return PatientResponse DTO
 */
fun Patient.toResponse() = PatientResponse(
    patientId = this.patientId,
    name = this.name,
    gender = this.gender,
    birthDate = this.birthDate,
    version = this.version
)
