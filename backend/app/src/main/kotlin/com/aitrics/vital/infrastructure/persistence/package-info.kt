/**
 * Persistence Infrastructure (영속성 인프라스트럭처)
 *
 * 이 패키지는 데이터베이스 접근을 위한 구현체를 정의합니다.
 * - JPA Entity: 데이터베이스 테이블 매핑
 * - Repository Implementation: 도메인 리포지토리 구현
 * - Entity <-> Domain Model 변환
 *
 * 낙관적 잠금은 JPA @Version 어노테이션으로 구현됩니다.
 *
 * @see com.aitrics.vital.domain.repository 리포지토리 인터페이스
 */
package com.aitrics.vital.infrastructure.persistence
