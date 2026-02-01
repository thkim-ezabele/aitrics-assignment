package com.aitrics.vital.infrastructure.config

import io.swagger.v3.oas.models.Components
import io.swagger.v3.oas.models.OpenAPI
import io.swagger.v3.oas.models.info.Contact
import io.swagger.v3.oas.models.info.Info
import io.swagger.v3.oas.models.info.License
import io.swagger.v3.oas.models.security.SecurityRequirement
import io.swagger.v3.oas.models.security.SecurityScheme
import io.swagger.v3.oas.models.servers.Server
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

/**
 * OpenAPI/Swagger configuration for API documentation.
 *
 * This configuration sets up:
 * - API metadata (title, version, description)
 * - Bearer token authentication scheme
 * - Server information for different environments
 *
 * Access the documentation at:
 * - Swagger UI: /swagger-ui.html
 * - OpenAPI Spec: /api-docs
 */
@Configuration
class OpenApiConfig {

    @Bean
    fun customOpenAPI(): OpenAPI {
        return OpenAPI()
            .info(
                Info()
                    .title("AITRICS Vital Monitoring API")
                    .version("1.0.0")
                    .description(
                        """
                        |## Overview
                        |환자 Vital Signs 데이터 관리 및 Rule 기반 위험도 스코어링 REST API
                        |
                        |## Features
                        |- Patient CRUD with Optimistic Locking
                        |- Vital Signs UPSERT with Optimistic Locking
                        |- Risk Inference based on vital signs analysis
                        |
                        |## Authentication
                        |All endpoints require Bearer Token authentication.
                        |Include the token in the Authorization header:
                        |```
                        |Authorization: Bearer <your-token>
                        |```
                        """.trimMargin()
                    )
                    .contact(
                        Contact()
                            .name("AITRICS Backend Team")
                            .email("backend@aitrics.com")
                            .url("https://www.aitrics.com")
                    )
                    .license(
                        License()
                            .name("Proprietary")
                            .url("https://www.aitrics.com/license")
                    )
            )
            .addServersItem(
                Server()
                    .url("http://localhost:8080")
                    .description("Local Development Server")
            )
            .addSecurityItem(
                SecurityRequirement().addList("Bearer Token")
            )
            .components(
                Components()
                    .addSecuritySchemes(
                        "Bearer Token",
                        SecurityScheme()
                            .type(SecurityScheme.Type.HTTP)
                            .scheme("bearer")
                            .bearerFormat("JWT")
                            .description("Bearer Token을 입력하세요 (Bearer prefix 없이 토큰만 입력)")
                    )
            )
    }
}
