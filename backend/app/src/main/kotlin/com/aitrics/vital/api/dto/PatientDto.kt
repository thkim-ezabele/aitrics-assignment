package com.aitrics.vital.api.dto

import com.fasterxml.jackson.annotation.JsonProperty
import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Pattern
import java.time.LocalDate

/**
 * 환자 등록 요청 DTO
 *
 * @property patientId 환자 고유 식별자
 * @property name 환자 이름
 * @property gender 환자 성별 (M: 남성, F: 여성)
 * @property birthDate 환자 생년월일
 */
@Schema(description = "환자 등록 요청")
data class RegisterPatientRequest(
    @field:NotBlank(message = "Patient ID is required")
    @field:Schema(description = "환자 고유 식별자", example = "P001", required = true)
    @JsonProperty("patient_id")
    val patientId: String,

    @field:NotBlank(message = "Name is required")
    @field:Schema(description = "환자 이름", example = "홍길동", required = true)
    val name: String,

    @field:NotBlank(message = "Gender is required")
    @field:Pattern(regexp = "^[MF]$", message = "Gender must be M or F")
    @field:Schema(description = "성별 (M: 남성, F: 여성)", example = "M", allowableValues = ["M", "F"], required = true)
    val gender: String,

    @field:NotNull(message = "Birth date is required")
    @field:Schema(description = "생년월일 (ISO 8601 형식)", example = "1990-01-15", required = true)
    @JsonProperty("birth_date")
    val birthDate: LocalDate
)

/**
 * 환자 업데이트 요청 DTO
 *
 * @property name 환자 이름
 * @property gender 환자 성별 (M: 남성, F: 여성)
 * @property birthDate 환자 생년월일
 * @property version 낙관적 잠금을 위한 버전 (충돌 검증용)
 */
@Schema(description = "환자 정보 수정 요청")
data class UpdatePatientRequest(
    @field:NotBlank(message = "Name is required")
    @field:Schema(description = "환자 이름", example = "김철수")
    val name: String,

    @field:NotBlank(message = "Gender is required")
    @field:Pattern(regexp = "^[MF]$", message = "Gender must be M or F")
    @field:Schema(description = "성별", example = "M", allowableValues = ["M", "F"])
    val gender: String,

    @field:NotNull(message = "Birth date is required")
    @field:Schema(description = "생년월일", example = "1990-01-15")
    @JsonProperty("birth_date")
    val birthDate: LocalDate,

    @field:NotNull(message = "Version is required")
    @field:Schema(description = "낙관적 잠금을 위한 버전 번호. 조회 시 받은 version 값을 그대로 전송해야 합니다.", example = "0")
    val version: Long
)

/**
 * 환자 응답 DTO
 *
 * @property patientId 환자 고유 식별자
 * @property name 환자 이름
 * @property gender 환자 성별
 * @property birthDate 환자 생년월일
 * @property version 현재 버전 (낙관적 잠금)
 */
@Schema(description = "환자 정보 응답")
data class PatientResponse(
    @Schema(description = "환자 고유 식별자", example = "P001")
    @JsonProperty("patient_id")
    val patientId: String,

    @Schema(description = "환자 이름", example = "홍길동")
    val name: String,

    @Schema(description = "성별", example = "M")
    val gender: String,

    @Schema(description = "생년월일", example = "1990-01-15")
    @JsonProperty("birth_date")
    val birthDate: LocalDate,

    @Schema(description = "버전 번호 (수정 시 이 값을 전송)", example = "0")
    val version: Long
)
