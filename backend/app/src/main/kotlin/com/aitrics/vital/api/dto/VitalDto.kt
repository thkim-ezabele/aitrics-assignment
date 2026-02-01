package com.aitrics.vital.api.dto

import com.aitrics.vital.domain.model.VitalType
import com.fasterxml.jackson.annotation.JsonProperty
import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import java.time.Instant

/**
 * UPSERT 요청 DTO
 *
 * 활력징후 데이터의 생성 또는 업데이트 요청을 나타냅니다.
 *
 * @property patientId 환자 고유 식별자
 * @property recordedAt 측정 시각 (ISO 8601 형식)
 * @property vitalType 활력징후 유형 (HR, RR, SBP, DBP, SpO2, BT)
 * @property value 측정값
 * @property version 기대 버전 (신규 생성 시 0 또는 1, 업데이트 시 현재 버전)
 */
@Schema(description = "Vital 데이터 UPSERT 요청")
data class UpsertVitalRequest(
    @field:NotBlank(message = "patient_id is required")
    @field:Schema(description = "환자 고유 식별자", example = "P001", required = true)
    @JsonProperty("patient_id")
    val patientId: String,

    @field:NotNull(message = "recorded_at is required")
    @field:Schema(description = "측정 시각 (ISO 8601 UTC)", example = "2024-01-15T10:30:00Z", required = true)
    @JsonProperty("recorded_at")
    val recordedAt: Instant,

    @field:NotNull(message = "vital_type is required")
    @field:Schema(
        description = "활력징후 유형",
        example = "HR",
        allowableValues = ["HR", "RR", "SBP", "DBP", "SpO2", "BT"],
        required = true
    )
    @JsonProperty("vital_type")
    val vitalType: VitalType,

    @field:NotNull(message = "value is required")
    @field:Schema(
        description = """측정값. 각 유형별 일반적인 범위:
        - HR (심박수): 60-100 bpm
        - RR (호흡수): 12-20 회/분
        - SBP (수축기 혈압): 90-140 mmHg
        - DBP (이완기 혈압): 60-90 mmHg
        - SpO2 (산소포화도): 95-100 %
        - BT (체온): 36.1-37.2 C""",
        example = "72.0",
        required = true
    )
    val value: Double,

    @field:NotNull(message = "version is required")
    @field:Schema(
        description = "낙관적 잠금 버전. 새 데이터는 0 또는 1, 수정 시 현재 버전 전송",
        example = "0",
        required = true
    )
    val version: Long
)

/**
 * UPSERT 응답 DTO
 *
 * 활력징후 데이터의 생성 또는 업데이트 결과를 반환합니다.
 *
 * @property patientId 환자 고유 식별자
 * @property recordedAt 측정 시각
 * @property vitalType 활력징후 유형
 * @property value 저장된 측정값
 * @property version 현재 버전 (다음 업데이트 시 사용)
 * @property action 수행된 액션 ("CREATED" 또는 "UPDATED")
 */
@Schema(description = "Vital 데이터 UPSERT 응답")
data class UpsertVitalResponse(
    @Schema(description = "환자 고유 식별자", example = "P001")
    @JsonProperty("patient_id")
    val patientId: String,

    @Schema(description = "측정 시각 (ISO 8601 UTC)", example = "2024-01-15T10:30:00Z")
    @JsonProperty("recorded_at")
    val recordedAt: Instant,

    @Schema(description = "활력징후 유형", example = "HR")
    @JsonProperty("vital_type")
    val vitalType: VitalType,

    @Schema(description = "저장된 측정값", example = "72.0")
    val value: Double,

    @Schema(description = "현재 버전 (다음 수정 시 이 값을 전송)", example = "1")
    val version: Long,

    @Schema(
        description = "수행된 작업 (CREATED: 새로 생성, UPDATED: 기존 데이터 수정)",
        example = "CREATED",
        allowableValues = ["CREATED", "UPDATED"]
    )
    val action: String
)

/**
 * 활력징후 조회 응답 DTO
 *
 * 특정 환자의 특정 유형 활력징후 목록을 반환합니다.
 *
 * @property patientId 환자 고유 식별자
 * @property vitalType 활력징후 유형
 * @property items 활력징후 아이템 목록
 */
@Schema(description = "환자별 Vital 데이터 조회 응답")
data class VitalResponse(
    @Schema(description = "환자 고유 식별자", example = "P001")
    @JsonProperty("patient_id")
    val patientId: String,

    @Schema(description = "활력징후 유형", example = "HR")
    @JsonProperty("vital_type")
    val vitalType: VitalType,

    @Schema(description = "측정 데이터 목록")
    val items: List<VitalItem>
)

/**
 * 활력징후 아이템 DTO
 *
 * 개별 활력징후 측정 데이터를 나타냅니다.
 *
 * @property recordedAt 측정 시각
 * @property value 측정값
 * @property version 현재 버전
 */
@Schema(description = "개별 Vital 측정 데이터")
data class VitalItem(
    @Schema(description = "측정 시각 (ISO 8601 UTC)", example = "2024-01-15T10:30:00Z")
    @JsonProperty("recorded_at")
    val recordedAt: Instant,

    @Schema(description = "측정값", example = "72.0")
    val value: Double,

    @Schema(description = "현재 버전", example = "1")
    val version: Long
)
