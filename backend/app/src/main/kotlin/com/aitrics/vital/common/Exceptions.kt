package com.aitrics.vital.common

/**
 * Custom Exception Classes for Domain Errors
 * 도메인 에러를 위한 커스텀 예외 클래스
 *
 * 이 파일은 도메인 에러를 HTTP 응답으로 변환할 때 사용되는
 * 예외 클래스들을 정의합니다.
 */

/**
 * 리소스를 찾을 수 없을 때 발생하는 예외
 * HTTP 404 Not Found로 매핑됩니다.
 *
 * @param message 에러 메시지
 */
class NotFoundException(message: String) : RuntimeException(message)

/**
 * 리소스 충돌이 발생했을 때 발생하는 예외
 * HTTP 409 Conflict로 매핑됩니다.
 * 중복 생성, 버전 불일치 등의 상황에서 사용됩니다.
 *
 * @param message 에러 메시지
 */
class ConflictException(message: String) : RuntimeException(message)
