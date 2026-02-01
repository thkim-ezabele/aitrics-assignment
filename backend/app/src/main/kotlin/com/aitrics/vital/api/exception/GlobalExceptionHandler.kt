package com.aitrics.vital.api.exception

import com.aitrics.vital.common.ConflictException
import com.aitrics.vital.common.NotFoundException
import io.swagger.v3.oas.annotations.media.Schema
import org.slf4j.LoggerFactory
import org.springframework.dao.OptimisticLockingFailureException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.AuthenticationException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import java.time.Instant

/**
 * Global Exception Handler
 * 전역 예외 처리기
 *
 * 애플리케이션 전체에서 발생하는 예외를 일관된 형식으로 처리합니다.
 * 각 예외 타입에 따라 적절한 HTTP 상태 코드와 에러 응답을 반환합니다.
 *
 * 처리하는 예외 타입:
 * - AuthenticationException: 401 Unauthorized
 * - NotFoundException: 404 Not Found
 * - ConflictException: 409 Conflict
 * - OptimisticLockingFailureException: 409 Conflict (버전 불일치)
 * - MethodArgumentNotValidException: 400 Bad Request (유효성 검증 실패)
 * - Exception: 500 Internal Server Error (기타 예외)
 */
@RestControllerAdvice
class GlobalExceptionHandler {

    private val logger = LoggerFactory.getLogger(GlobalExceptionHandler::class.java)

    /**
     * 인증 예외 처리
     * Spring Security 인증 실패 시 발생합니다.
     *
     * @param ex AuthenticationException
     * @return 401 Unauthorized 응답
     */
    @ExceptionHandler(AuthenticationException::class)
    fun handleAuthenticationException(ex: AuthenticationException): ResponseEntity<ErrorResponse> {
        return ResponseEntity
            .status(HttpStatus.UNAUTHORIZED)
            .body(ErrorResponse(
                code = "UNAUTHORIZED",
                message = "Authentication failed"
            ))
    }

    /**
     * 리소스 미발견 예외 처리
     * 요청한 리소스를 찾을 수 없을 때 발생합니다.
     *
     * @param ex NotFoundException
     * @return 404 Not Found 응답
     */
    @ExceptionHandler(NotFoundException::class)
    fun handleNotFound(ex: NotFoundException): ResponseEntity<ErrorResponse> {
        return ResponseEntity
            .status(HttpStatus.NOT_FOUND)
            .body(ErrorResponse("NOT_FOUND", ex.message ?: "Resource not found"))
    }

    /**
     * 리소스 충돌 예외 처리
     * 중복 생성 등 리소스 충돌 시 발생합니다.
     *
     * @param ex ConflictException
     * @return 409 Conflict 응답
     */
    @ExceptionHandler(ConflictException::class)
    fun handleConflict(ex: ConflictException): ResponseEntity<ErrorResponse> {
        return ResponseEntity
            .status(HttpStatus.CONFLICT)
            .body(ErrorResponse("CONFLICT", ex.message ?: "Resource conflict"))
    }

    /**
     * 낙관적 잠금 실패 예외 처리
     * 동시 수정으로 인한 버전 불일치 시 발생합니다.
     *
     * @param ex OptimisticLockingFailureException
     * @return 409 Conflict 응답
     */
    @ExceptionHandler(OptimisticLockingFailureException::class)
    fun handleOptimisticLock(ex: OptimisticLockingFailureException): ResponseEntity<ErrorResponse> {
        return ResponseEntity
            .status(HttpStatus.CONFLICT)
            .body(ErrorResponse("VERSION_MISMATCH", "Resource was modified by another request"))
    }

    /**
     * 유효성 검증 예외 처리
     * 요청 본문의 유효성 검증 실패 시 발생합니다.
     *
     * @param ex MethodArgumentNotValidException
     * @return 400 Bad Request 응답
     */
    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleValidation(ex: MethodArgumentNotValidException): ResponseEntity<ErrorResponse> {
        val errors = ex.bindingResult.fieldErrors.map { "${it.field}: ${it.defaultMessage}" }
        return ResponseEntity
            .status(HttpStatus.BAD_REQUEST)
            .body(ErrorResponse("VALIDATION_ERROR", errors.joinToString(", ")))
    }

    /**
     * 일반 예외 처리
     * 위에서 처리되지 않은 모든 예외를 처리합니다.
     * 보안을 위해 상세 에러 메시지는 노출하지 않습니다.
     *
     * @param ex Exception
     * @return 500 Internal Server Error 응답
     */
    @ExceptionHandler(Exception::class)
    fun handleGeneral(ex: Exception): ResponseEntity<ErrorResponse> {
        logger.error("Unexpected error occurred: ${ex.message}", ex)
        return ResponseEntity
            .status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(ErrorResponse("INTERNAL_ERROR", ex.message ?: "An unexpected error occurred"))
    }
}

/**
 * Error Response DTO
 * 에러 응답 데이터 전송 객체
 *
 * 모든 에러 응답에 사용되는 일관된 형식입니다.
 *
 * @property code 에러 코드 (예: "NOT_FOUND", "VALIDATION_ERROR")
 * @property message 사람이 읽을 수 있는 에러 메시지
 * @property timestamp 에러 발생 시각 (ISO 8601 형식)
 */
@Schema(description = "에러 응답")
data class ErrorResponse(
    @Schema(description = "에러 코드", example = "NOT_FOUND")
    val code: String,

    @Schema(description = "에러 메시지", example = "Patient not found: P001")
    val message: String,

    @Schema(description = "에러 발생 시각", example = "2024-01-15T10:30:00Z")
    val timestamp: Instant = Instant.now()
)
