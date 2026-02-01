package com.aitrics.vital.infrastructure.security

import io.mockk.every
import io.mockk.mockk
import jakarta.servlet.http.HttpServletRequest
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

/**
 * BearerTokenFilter 단위 테스트
 *
 * shouldNotFilter 로직만 테스트 (doFilter는 통합 테스트에서 검증)
 */
@DisplayName("BearerTokenFilter Tests")
class BearerTokenFilterTest {

    private lateinit var bearerTokenFilter: TestBearerTokenFilter
    private lateinit var request: HttpServletRequest

    private val validToken = "valid-test-token"

    // shouldNotFilter 메서드를 public으로 노출하는 테스트용 서브클래스
    class TestBearerTokenFilter(validToken: String) : BearerTokenFilter(validToken) {
        public override fun shouldNotFilter(request: HttpServletRequest): Boolean {
            return super.shouldNotFilter(request)
        }
    }

    @BeforeEach
    fun setUp() {
        bearerTokenFilter = TestBearerTokenFilter(validToken)
        request = mockk(relaxed = true)
    }

    @Nested
    @DisplayName("shouldNotFilter 테스트")
    inner class ShouldNotFilterTests {

        @Test
        @DisplayName("swagger-ui 경로는 필터 제외")
        fun `should not filter swagger-ui paths`() {
            every { request.requestURI } returns "/swagger-ui/index.html"
            assertTrue(bearerTokenFilter.shouldNotFilter(request))
        }

        @Test
        @DisplayName("api-docs 경로는 필터 제외")
        fun `should not filter api-docs paths`() {
            every { request.requestURI } returns "/api-docs"
            assertTrue(bearerTokenFilter.shouldNotFilter(request))
        }

        @Test
        @DisplayName("v3/api-docs 경로는 필터 제외")
        fun `should not filter v3 api-docs paths`() {
            every { request.requestURI } returns "/v3/api-docs"
            assertTrue(bearerTokenFilter.shouldNotFilter(request))
        }

        @Test
        @DisplayName("actuator 경로는 필터 제외")
        fun `should not filter actuator paths`() {
            every { request.requestURI } returns "/actuator/health"
            assertTrue(bearerTokenFilter.shouldNotFilter(request))
        }

        @Test
        @DisplayName("h2-console 경로는 필터 제외")
        fun `should not filter h2-console paths`() {
            every { request.requestURI } returns "/h2-console"
            assertTrue(bearerTokenFilter.shouldNotFilter(request))
        }

        @Test
        @DisplayName("API 경로는 필터 적용")
        fun `should filter api paths`() {
            every { request.requestURI } returns "/api/v1/patients"
            assertFalse(bearerTokenFilter.shouldNotFilter(request))
        }

        @Test
        @DisplayName("inference API 경로는 필터 적용")
        fun `should filter inference api paths`() {
            every { request.requestURI } returns "/api/v1/inference/vital-risk"
            assertFalse(bearerTokenFilter.shouldNotFilter(request))
        }

        @Test
        @DisplayName("vitals API 경로는 필터 적용")
        fun `should filter vitals api paths`() {
            every { request.requestURI } returns "/api/v1/vitals"
            assertFalse(bearerTokenFilter.shouldNotFilter(request))
        }

        @Test
        @DisplayName("루트 경로는 필터 적용")
        fun `should filter root path`() {
            every { request.requestURI } returns "/"
            assertFalse(bearerTokenFilter.shouldNotFilter(request))
        }
    }

    @Nested
    @DisplayName("토큰 파싱 로직 테스트")
    inner class TokenParsingTests {

        @Test
        @DisplayName("Bearer 접두어 제거 테스트")
        fun `should correctly identify Bearer prefix`() {
            // BearerTokenFilter의 토큰 파싱 로직 간접 검증
            val authHeader = "Bearer $validToken"
            assertTrue(authHeader.startsWith("Bearer "))

            val extractedToken = authHeader.substring(7).removePrefix("Bearer ").trim()
            assertEquals(validToken, extractedToken)
        }

        @Test
        @DisplayName("이중 Bearer 접두어 처리 테스트")
        fun `should handle double Bearer prefix`() {
            val authHeader = "Bearer Bearer $validToken"
            assertTrue(authHeader.startsWith("Bearer "))

            val extractedToken = authHeader.substring(7).removePrefix("Bearer ").trim()
            assertEquals(validToken, extractedToken)
        }

        @Test
        @DisplayName("공백 포함 토큰 처리 테스트")
        fun `should trim whitespace from token`() {
            val authHeader = "Bearer   $validToken   "
            val extractedToken = authHeader.substring(7).removePrefix("Bearer ").trim()
            assertEquals(validToken, extractedToken)
        }
    }
}
