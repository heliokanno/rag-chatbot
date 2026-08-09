package com.example.ragchatbot.property;

import com.example.ragchatbot.entrypoint.rest.ChatController;
import com.example.ragchatbot.domain.entity.User;
import com.example.ragchatbot.infrastructure.exception.GlobalExceptionHandler;
import com.example.ragchatbot.application.service.ChatbotService;
import net.jqwik.api.*;
import net.jqwik.api.lifecycle.BeforeProperty;
import org.mockito.Mockito;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Property 5: Whitespace message rejection
 *
 * For any string composed entirely of whitespace characters (including empty string),
 * submitting it as a chat message SHALL be rejected and the conversation state SHALL
 * remain unchanged.
 *
 * <p><b>Validates: Requirements 2.9</b></p>
 */
@Tag("full-platform-upgrade")
class WhitespaceMessageRejectionPropertyTest {

    private MockMvc mockMvc;
    private ChatbotService chatbotService;

    @BeforeProperty
    void setUp() {
        chatbotService = Mockito.mock(ChatbotService.class);
        ChatController chatController = new ChatController(chatbotService);

        // Create a mock User for @AuthenticationPrincipal resolution
        User mockUser = new User("testuser", "hashedpassword");
        mockUser.setId(1L);

        mockMvc = MockMvcBuilders
                .standaloneSetup(chatController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalResolver(mockUser))
                .build();
    }

    @Property(tries = 100)
    @Tag("full-platform-upgrade")
    void whitespaceOnlyMessagesShouldBeRejectedWith400(
            @ForAll("whitespaceStrings") String whitespaceMessage) throws Exception {

        String jsonBody = "{\"message\": " + escapeJson(whitespaceMessage) + "}";

        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Message is required"));

        // Verify conversation state is unchanged — ChatbotService was never called
        verify(chatbotService, never()).chat(anyLong(), any(), any());

        // Reset mock for next iteration
        Mockito.reset(chatbotService);
    }

    @Property(tries = 100)
    @Tag("full-platform-upgrade")
    void nullMessageShouldBeRejectedWith400() throws Exception {
        String jsonBody = "{\"message\": null}";

        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Message is required"));

        // Verify conversation state is unchanged
        verify(chatbotService, never()).chat(anyLong(), any(), any());

        Mockito.reset(chatbotService);
    }

    // --- Generators ---

    @Provide
    Arbitrary<String> whitespaceStrings() {
        return Arbitraries.oneOf(
                // Empty string
                Arbitraries.just(""),
                // Only spaces
                Arbitraries.integers().between(1, 50)
                        .map(n -> " ".repeat(n)),
                // Only tabs
                Arbitraries.integers().between(1, 20)
                        .map(n -> "\t".repeat(n)),
                // Only newlines
                Arbitraries.integers().between(1, 20)
                        .map(n -> "\n".repeat(n)),
                // Only carriage returns
                Arbitraries.integers().between(1, 10)
                        .map(n -> "\r".repeat(n)),
                // Mixed whitespace characters
                Arbitraries.integers().between(1, 30)
                        .flatMap(len -> Arbitraries.strings()
                                .withChars(' ', '\t', '\n', '\r')
                                .ofLength(len))
        );
    }

    // --- Helpers ---

    /**
     * Properly escapes a string value for inclusion in JSON.
     */
    private String escapeJson(String value) {
        if (value == null) {
            return "null";
        }
        StringBuilder sb = new StringBuilder("\"");
        for (char c : value.toCharArray()) {
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> sb.append(c);
            }
        }
        sb.append("\"");
        return sb.toString();
    }

    /**
     * Custom argument resolver that injects a mock User for @AuthenticationPrincipal parameters.
     */
    static class AuthenticationPrincipalResolver implements HandlerMethodArgumentResolver {

        private final User user;

        AuthenticationPrincipalResolver(User user) {
            this.user = user;
        }

        @Override
        public boolean supportsParameter(MethodParameter parameter) {
            return parameter.hasParameterAnnotation(AuthenticationPrincipal.class);
        }

        @Override
        public Object resolveArgument(MethodParameter parameter,
                                      ModelAndViewContainer mavContainer,
                                      NativeWebRequest webRequest,
                                      WebDataBinderFactory binderFactory) {
            return user;
        }
    }
}
