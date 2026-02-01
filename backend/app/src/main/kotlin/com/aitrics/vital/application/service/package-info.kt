/**
 * Application Service Layer (애플리케이션 서비스 계층)
 *
 * 이 패키지는 유스케이스를 구현하는 애플리케이션 서비스를 정의합니다.
 * - 트랜잭션 경계 관리
 * - 도메인 서비스 조율 (Orchestration)
 * - 도메인 이벤트 발행 (향후 확장)
 * - 낙관적 잠금(Optimistic Locking) 충돌 처리
 *
 * @see com.aitrics.vital.domain.service 도메인 서비스
 * @see com.aitrics.vital.domain.repository 리포지토리 인터페이스
 */
package com.aitrics.vital.application.service
