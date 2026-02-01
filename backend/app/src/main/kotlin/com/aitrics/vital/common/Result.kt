package com.aitrics.vital.common

/**
 * Result Pattern Implementation (결과 패턴 구현)
 *
 * 도메인 연산의 결과를 명시적으로 표현하는 봉인 클래스입니다.
 * 예외 대신 명시적인 실패 타입을 사용하여 안전한 에러 처리를 제공합니다.
 *
 * @param T 성공 시 반환되는 데이터 타입
 */
sealed class Result<out T> {
    /**
     * 연산 성공을 나타냅니다.
     * @property data 성공 시 반환되는 데이터
     */
    data class Success<T>(val data: T) : Result<T>()

    /**
     * 연산 실패를 나타냅니다.
     * @property error 발생한 도메인 에러
     */
    data class Failure(val error: DomainError) : Result<Nothing>()

    /**
     * 결과가 성공인지 확인합니다.
     */
    val isSuccess: Boolean
        get() = this is Success

    /**
     * 결과가 실패인지 확인합니다.
     */
    val isFailure: Boolean
        get() = this is Failure

    /**
     * 성공 시 데이터를 반환하고, 실패 시 null을 반환합니다.
     */
    fun getOrNull(): T? = when (this) {
        is Success -> data
        is Failure -> null
    }

    /**
     * 성공 시 데이터를 반환하고, 실패 시 기본값을 반환합니다.
     */
    fun getOrDefault(default: @UnsafeVariance T): T = when (this) {
        is Success -> data
        is Failure -> default
    }

    /**
     * 결과를 변환합니다.
     */
    inline fun <R> map(transform: (T) -> R): Result<R> = when (this) {
        is Success -> Success(transform(data))
        is Failure -> this
    }

    /**
     * 결과를 다른 Result로 변환합니다 (flatMap).
     */
    inline fun <R> flatMap(transform: (T) -> Result<R>): Result<R> = when (this) {
        is Success -> transform(data)
        is Failure -> this
    }

    /**
     * 성공/실패에 따라 다른 처리를 수행합니다.
     */
    inline fun <R> fold(
        onSuccess: (T) -> R,
        onFailure: (DomainError) -> R
    ): R = when (this) {
        is Success -> onSuccess(data)
        is Failure -> onFailure(error)
    }

    companion object {
        /**
         * 성공 결과를 생성합니다.
         */
        fun <T> success(data: T): Result<T> = Success(data)

        /**
         * 실패 결과를 생성합니다.
         */
        fun <T> failure(error: DomainError): Result<T> = Failure(error)
    }
}

/**
 * Domain Error Hierarchy (도메인 에러 계층)
 *
 * 비즈니스 도메인에서 발생할 수 있는 모든 에러를 정의합니다.
 * 각 에러는 적절한 HTTP 상태 코드로 매핑됩니다.
 */
sealed class DomainError {
    /**
     * 환자 관련 에러 (Patient Errors)
     */
    sealed class Patient : DomainError() {
        /** 환자를 찾을 수 없음 (404 Not Found) */
        data class NotFound(val patientId: String) : Patient()

        /** 환자가 이미 존재함 (409 Conflict) */
        data class AlreadyExists(val patientId: String) : Patient()
    }

    /**
     * 활력징후 관련 에러 (Vital Errors)
     */
    sealed class Vital : DomainError() {
        /** 활력징후 데이터를 찾을 수 없음 (404 Not Found) */
        data class NotFound(val patientId: String, val recordedAt: String) : Vital()

        /** 유효하지 않은 활력징후 값 (400 Bad Request) */
        data class InvalidValue(val vitalType: String, val value: String, val reason: String) : Vital()
    }

    /**
     * 동시성 관련 에러 (Concurrency Errors)
     */
    sealed class Concurrency : DomainError() {
        /** 버전 불일치 - 낙관적 잠금 실패 (409 Conflict) */
        data class VersionMismatch(
            val entityType: String,
            val entityId: String,
            val expectedVersion: Long,
            val actualVersion: Long
        ) : Concurrency()

        /** 동시 수정 충돌 (409 Conflict) */
        data class ConcurrentModification(val message: String) : Concurrency()
    }

    /**
     * 유효성 검증 에러 (Validation Errors)
     */
    sealed class Validation : DomainError() {
        /** 필수 필드 누락 (400 Bad Request) */
        data class RequiredFieldMissing(val fieldName: String) : Validation()

        /** 유효하지 않은 형식 (400 Bad Request) */
        data class InvalidFormat(val fieldName: String, val expectedFormat: String) : Validation()

        /** 범위 초과 (400 Bad Request) */
        data class OutOfRange(val fieldName: String, val min: String, val max: String) : Validation()
    }

    /**
     * 인증/인가 관련 에러 (Auth Errors) - Phase 2에서 확장
     */
    sealed class Auth : DomainError() {
        /** 인증 실패 (401 Unauthorized) */
        object Unauthorized : Auth()

        /** 권한 없음 (403 Forbidden) */
        data class Forbidden(val resource: String, val action: String) : Auth()

        /** 토큰 만료 (401 Unauthorized) */
        object TokenExpired : Auth()
    }

    /**
     * 위험도 추론 관련 에러 (Risk Inference Errors) - Phase 5에서 확장
     */
    sealed class RiskInference : DomainError() {
        /** 추론 모델 사용 불가 (503 Service Unavailable) */
        object ModelUnavailable : RiskInference()

        /** 추론 실패 (500 Internal Server Error) */
        data class InferenceFailed(val reason: String) : RiskInference()

        /** 불충분한 데이터 (422 Unprocessable Entity) */
        data class InsufficientData(val required: Int, val actual: Int) : RiskInference()
    }
}

/**
 * DomainError to Exception Conversion
 * DomainError를 RuntimeException으로 변환
 *
 * Result 패턴에서 발생한 도메인 에러를 GlobalExceptionHandler가
 * 처리할 수 있는 예외로 변환합니다.
 *
 * @return 해당 DomainError에 대응하는 RuntimeException
 */
fun DomainError.toException(): RuntimeException = when (this) {
    is DomainError.Patient.NotFound -> NotFoundException("Patient not found: $patientId")
    is DomainError.Patient.AlreadyExists -> ConflictException("Patient already exists: $patientId")
    is DomainError.Concurrency.VersionMismatch -> ConflictException(
        "Version mismatch for $entityType($entityId): expected $expectedVersion, actual $actualVersion"
    )
    is DomainError.Concurrency.ConcurrentModification -> ConflictException(message)
    is DomainError.Vital.NotFound -> NotFoundException("Vital not found for patient $patientId at $recordedAt")
    is DomainError.Vital.InvalidValue -> IllegalArgumentException("Invalid $vitalType value '$value': $reason")
    is DomainError.Validation.RequiredFieldMissing -> IllegalArgumentException("Required field missing: $fieldName")
    is DomainError.Validation.InvalidFormat -> IllegalArgumentException("Invalid format for $fieldName: expected $expectedFormat")
    is DomainError.Validation.OutOfRange -> IllegalArgumentException("$fieldName out of range: must be between $min and $max")
    is DomainError.Auth.Unauthorized -> org.springframework.security.access.AccessDeniedException("Unauthorized")
    is DomainError.Auth.Forbidden -> org.springframework.security.access.AccessDeniedException("Forbidden: $action on $resource")
    is DomainError.Auth.TokenExpired -> org.springframework.security.access.AccessDeniedException("Token expired")
    is DomainError.RiskInference.ModelUnavailable -> RuntimeException("Risk inference model is unavailable")
    is DomainError.RiskInference.InferenceFailed -> RuntimeException("Risk inference failed: $reason")
    is DomainError.RiskInference.InsufficientData -> RuntimeException("Insufficient data: required $required, actual $actual")
}
