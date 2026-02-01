package com.aitrics.vital

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.runApplication

/**
 * AITRICS Vital Signs Monitoring System
 * 활력징후 모니터링 시스템 메인 애플리케이션
 *
 * 이 애플리케이션은 환자의 활력징후(Vital Signs)를 수집, 저장, 분석하여
 * 위험도를 추론하는 시스템입니다.
 *
 * 주요 기능:
 * - 환자 정보 관리 (Patient Management)
 * - 활력징후 데이터 수집 및 저장 (Vital Signs Collection)
 * - 위험도 추론 및 알림 (Risk Inference - Phase 5)
 *
 * 기술 스택:
 * - Spring Boot 3.2.x
 * - Kotlin 1.9.x
 * - PostgreSQL (with Optimistic Locking)
 * - Spring Security (Phase 2)
 *
 * @see com.aitrics.vital.api API 계층
 * @see com.aitrics.vital.application 애플리케이션 서비스 계층
 * @see com.aitrics.vital.domain 도메인 계층
 * @see com.aitrics.vital.infrastructure 인프라스트럭처 계층
 */
@SpringBootApplication
@ConfigurationPropertiesScan
class VitalApplication

/**
 * 애플리케이션 진입점
 *
 * @param args 커맨드 라인 인자
 */
fun main(args: Array<String>) {
    runApplication<VitalApplication>(*args)
}
