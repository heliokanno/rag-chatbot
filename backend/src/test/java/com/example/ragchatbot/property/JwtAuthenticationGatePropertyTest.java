package com.example.ragchatbot.property;

import com.example.ragchatbot.infrastructure.persistence.UserRepository;
import com.example.ragchatbot.infrastructure.security.JwtAuthenticationFilter;
import com.example.ragchatbot.infrastructure.security.JwtUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import net.jqwik.api.*;
import net.jqwik.api.lifecycle.BeforeProperty;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Property 10: JWT authentication gate
 *
 * For any request to a protected endpoint without a valid JWT token
 * (missing, malformed, or expired), the Platform SHALL return 401
 * and never execute the handler logic.
 *
 * <p><b>Validates: Requirements 5.3</b></p>
 */
@Tag("full-platform-upgrade")
class JwtAuthenticationGatePropertyTest {

    private static final String JWT_SECRET = "test-secret-key-that-is-at-least-256-bits-long!!";
    private static final long JWT_EXPIRATION_MS = 3600000;

    private MockMvc mockMvc;

    @BeforeProperty
    void setUp() {
        SecurityContextHolder.clearContext();
        UserRepository userRepository = mock(UserRepository.class);
        JwtUtil jwtUtil = new JwtUtil(JWT_SECRET, JWT_EXPIRATION_MS);
        JwtAuthenticationFilter jwtFilter = new JwtAuthenticationFilter(jwtUtil, userRepository);

        // Build standalone MockMvc with:
        // 1. The real JwtAuthenticationFilter (processes the token)
        // 2. An enforcement filter that returns 401 when no authentication is set
        //    (mimicking Spring Security's authorization rules for protected endpoints)
        mockMvc = MockMvcBuilders
                .standaloneSetup(new ProtectedEndpointController())
                .addFilters(jwtFilter, new AuthenticationEnforcementFilter())
                .build();
    }

    // --- Properties ---

    @Property(tries = 100)
    @Tag("full-platform-upgrade")
    void malformedTokensShouldReturn401(@ForAll("arbitraryTokenStrings") String token) throws Exception {
        SecurityContextHolder.clearContext();
        mockMvc.perform(get("/api/conversations")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Example
    @Tag("full-platform-upgrade")
    void missingAuthorizationHeaderShouldReturn401() throws Exception {
        SecurityContextHolder.clearContext();
        mockMvc.perform(get("/api/conversations"))
                .andExpect(status().isUnauthorized());
    }

    @Property(tries = 100)
    @Tag("full-platform-upgrade")
    void nonBearerAuthorizationHeaderShouldReturn401(@ForAll("arbitraryTokenStrings") String token) throws Exception {
        SecurityContextHolder.clearContext();
        mockMvc.perform(get("/api/conversations")
                        .header("Authorization", "Basic " + token))
                .andExpect(status().isUnauthorized());
    }

    // --- Generators ---

    @Provide
    Arbitrary<String> arbitraryTokenStrings() {
        return Arbitraries.oneOf(
                // Random ASCII strings (malformed tokens)
                Arbitraries.strings().alpha().numeric().withChars('.', '-', '_')
                        .ofMinLength(0).ofMaxLength(500),
                // Strings that look like JWT structure but have invalid content
                Arbitraries.strings().alpha().ofMinLength(5).ofMaxLength(100)
                        .map(s -> s + "." + s + "." + s),
                // Empty and whitespace strings
                Arbitraries.of("", " ", "\t", "\n"),
                // Common attack patterns
                Arbitraries.of(
                        "null",
                        "undefined",
                        "eyJhbGciOiJub25lIn0.eyJzdWIiOiJ0ZXN0In0.",
                        "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJ0ZXN0IiwiZXhwIjoxfQ.invalid"
                )
        );
    }

    // --- Test infrastructure ---

    /**
     * Simple controller representing a protected endpoint.
     * If this code is ever reached, the request was not properly rejected.
     */
    @RestController
    @RequestMapping("/api/conversations")
    static class ProtectedEndpointController {
        @GetMapping
        public String listConversations() {
            return "should-not-execute";
        }
    }

    /**
     * Filter that enforces authentication after the JWT filter has processed the request.
     * If no authentication is set in the SecurityContext, returns 401 Unauthorized.
     * This mimics Spring Security's behavior for protected endpoints.
     */
    static class AuthenticationEnforcementFilter extends OncePerRequestFilter {
        @Override
        protected void doFilterInternal(HttpServletRequest request,
                                        HttpServletResponse response,
                                        FilterChain filterChain)
                throws ServletException, IOException {

            var auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth == null || !auth.isAuthenticated()) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                return;
            }
            filterChain.doFilter(request, response);
        }
    }
}
