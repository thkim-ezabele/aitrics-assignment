/**
 * Domain Model Layer (도메인 모델 계층)
 *
 * 이 패키지는 핵심 비즈니스 도메인 모델을 정의합니다.
 * - Entity: 식별자를 가진 도메인 객체 (Patient, Vital)
 * - Value Object: 불변의 값 객체 (VitalType, VitalValue)
 * - Aggregate Root: 일관성 경계의 루트 엔티티
 *
 * 모든 엔티티는 낙관적 잠금을 위한 version 필드를 포함합니다.
 *
 * @see com.aitrics.vital.domain.repository 리포지토리 인터페이스
 */
package com.aitrics.vital.domain.model
