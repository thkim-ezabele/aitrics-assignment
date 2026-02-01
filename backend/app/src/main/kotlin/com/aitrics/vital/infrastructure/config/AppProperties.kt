package com.aitrics.vital.infrastructure.config

import org.springframework.boot.context.properties.ConfigurationProperties

/**
 * Application Configuration Properties
 * 애플리케이션 설정 프로퍼티
 *
 * application.yml 또는 application.properties 파일의 'app' 프리픽스 설정을 바인딩합니다.
 * Spring Boot의 @ConfigurationPropertiesScan을 통해 자동으로 스캔됩니다.
 *
 * 설정 예시 (application.yml):
 * ```yaml
 * app:
 *   security:
 *     bearer-token: your-secret-token
 *   inference:
 *     time-window-hours: 24
 * ```
 */
@ConfigurationProperties(prefix = "app")
data class AppProperties(
    /**
     * 보안 관련 설정
     */
    val security: SecurityProperties = SecurityProperties(),

    /**
     * 위험도 추론 관련 설정
     */
    val inference: InferenceProperties = InferenceProperties()
) {
    /**
     * Security Properties
     * 보안 설정 프로퍼티
     *
     * @property bearerToken API 인증에 사용되는 Bearer 토큰
     */
    data class SecurityProperties(
        val bearerToken: String = ""
    )

    /**
     * Inference Properties
     * 추론 설정 프로퍼티
     *
     * @property timeWindowHours 위험도 추론에 사용할 활력징후 데이터의 시간 범위 (시간 단위)
     */
    data class InferenceProperties(
        val timeWindowHours: Int = 24
    )
}
