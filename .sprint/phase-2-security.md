# Phase 2: Security & Auth Middleware

> **담당**: DevOps, Developer

---

## 목표

Bearer Token 기반 인증 미들웨어 구현 및 401 Unauthorized 예외 처리

---

## 태스크 목록

### 2.1 SecurityConfig 작성 (DevOps)

**파일 위치**: `infrastructure/security/SecurityConfig.kt`

```kotlin
@Configuration
@EnableWebSecurity
class SecurityConfig(
    private val bearerTokenFilter: BearerTokenFilter
) {
    @Bean
    fun securityFilterChain(http: HttpSecurity): SecurityFilterChain {
        return http
            .csrf { it.disable() }
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
            .authorizeHttpRequests { auth ->
                auth
                    .requestMatchers("/swagger-ui/**", "/api-docs/**", "/v3/api-docs/**").permitAll()
                    .requestMatchers("/h2-console/**").permitAll()
                    .anyRequest().authenticated()
            }
            .addFilterBefore(bearerTokenFilter, UsernamePasswordAuthenticationFilter::class.java)
            .headers { it.frameOptions { frame -> frame.disable() } } // H2 Console
            .build()
    }
}
```

---

### 2.2 BearerTokenFilter 구현 (Developer)

**파일 위치**: `infrastructure/security/BearerTokenFilter.kt`

```kotlin
@Component
class BearerTokenFilter(
    @Value("\${app.security.bearer-token}")
    private val validToken: String
) : OncePerRequestFilter() {

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain
    ) {
        val authHeader = request.getHeader("Authorization")

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Missing or invalid Authorization header")
            return
        }

        val token = authHeader.substring(7)

        if (token != validToken) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Invalid token")
            return
        }

        // 인증 성공 - SecurityContext에 Authentication 설정
        val authentication = UsernamePasswordAuthenticationToken(
            "api-client", null, emptyList()
        )
        SecurityContextHolder.getContext().authentication = authentication

        filterChain.doFilter(request, response)
    }

    override fun shouldNotFilter(request: HttpServletRequest): Boolean {
        val path = request.requestURI
        return path.startsWith("/swagger-ui") ||
               path.startsWith("/api-docs") ||
               path.startsWith("/v3/api-docs") ||
               path.startsWith("/h2-console")
    }
}
```

---

### 2.3 예외 처리 (Developer)

**파일 위치**: `api/exception/GlobalExceptionHandler.kt`

```kotlin
@RestControllerAdvice
class GlobalExceptionHandler {

    @ExceptionHandler(AuthenticationException::class)
    fun handleAuthenticationException(ex: AuthenticationException): ResponseEntity<ErrorResponse> {
        return ResponseEntity
            .status(HttpStatus.UNAUTHORIZED)
            .body(ErrorResponse(
                code = "UNAUTHORIZED",
                message = "Authentication failed"
            ))
    }
}

data class ErrorResponse(
    val code: String,
    val message: String,
    val timestamp: Instant = Instant.now()
)
```

---

### 2.4 AppProperties 설정 클래스 (DevOps)

**파일 위치**: `infrastructure/config/AppProperties.kt`

```kotlin
@ConfigurationProperties(prefix = "app")
data class AppProperties(
    val security: SecurityProperties,
    val inference: InferenceProperties
) {
    data class SecurityProperties(
        val bearerToken: String
    )

    data class InferenceProperties(
        val timeWindowHours: Int = 24
    )
}
```

**Main Application 수정**:

```kotlin
@SpringBootApplication
@ConfigurationPropertiesScan
class VitalApplication

fun main(args: Array<String>) {
    runApplication<VitalApplication>(*args)
}
```

---

## 테스트 케이스

### 2.5 인증 테스트 (QA)

```kotlin
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class SecurityTest {

    @Autowired
    lateinit var restTemplate: TestRestTemplate

    @Test
    fun `인증 헤더 없이 요청하면 401 에러를 반환한다`() {
        val response = restTemplate.getForEntity("/api/v1/patients/P001", String::class.java)

        response.statusCode shouldBe HttpStatus.UNAUTHORIZED
    }

    @Test
    fun `잘못된 토큰으로 요청하면 401 에러를 반환한다`() {
        val headers = HttpHeaders().apply {
            set("Authorization", "Bearer invalid-token")
        }
        val entity = HttpEntity<String>(headers)

        val response = restTemplate.exchange(
            "/api/v1/patients/P001",
            HttpMethod.GET,
            entity,
            String::class.java
        )

        response.statusCode shouldBe HttpStatus.UNAUTHORIZED
    }

    @Test
    fun `올바른 토큰으로 요청하면 인증이 성공한다`() {
        val headers = HttpHeaders().apply {
            set("Authorization", "Bearer \${valid-token}")
        }
        val entity = HttpEntity<String>(headers)

        val response = restTemplate.exchange(
            "/api/v1/patients/P001",
            HttpMethod.GET,
            entity,
            String::class.java
        )

        response.statusCode shouldNotBe HttpStatus.UNAUTHORIZED
    }
}
```

---

## 완료 조건

- [ ] SecurityConfig 구현 완료
- [ ] BearerTokenFilter 구현 완료
- [ ] Swagger UI 접근 시 인증 제외 확인
- [ ] 401 Unauthorized 응답 형식 통일
- [ ] 인증 테스트 통과

---

## 다음 Phase 연계

Phase 3에서 구현할 Patient API는 이 인증 미들웨어를 통과해야만 접근 가능합니다.
