package com.example.ragchatbot.infrastructure.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;

class JwtUtilTest {

    private JwtUtil jwtUtil;

    // A 256-bit key (32 bytes) for HS256
    private static final String SECRET = "test-secret-key-that-is-at-least-256-bits-long!!";
    private static final long EXPIRATION_MS = 3600000; // 1 hour

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil(SECRET, EXPIRATION_MS);
    }

    private UserDetails createUserDetails(String username) {
        return new User(username, "password", Collections.emptyList());
    }

    @Test
    void generateToken_shouldReturnNonNullToken() {
        UserDetails userDetails = createUserDetails("testuser");

        String token = jwtUtil.generateToken(userDetails);

        assertNotNull(token);
        assertFalse(token.isBlank());
    }

    @Test
    void extractUsername_shouldReturnCorrectUsername() {
        UserDetails userDetails = createUserDetails("john");

        String token = jwtUtil.generateToken(userDetails);
        String extractedUsername = jwtUtil.extractUsername(token);

        assertEquals("john", extractedUsername);
    }

    @Test
    void isTokenValid_shouldReturnTrueForValidToken() {
        UserDetails userDetails = createUserDetails("alice");

        String token = jwtUtil.generateToken(userDetails);

        assertTrue(jwtUtil.isTokenValid(token, userDetails));
    }

    @Test
    void isTokenValid_shouldReturnFalseWhenUsernameDoesNotMatch() {
        UserDetails userDetails = createUserDetails("alice");
        UserDetails otherUser = createUserDetails("bob");

        String token = jwtUtil.generateToken(userDetails);

        assertFalse(jwtUtil.isTokenValid(token, otherUser));
    }

    @Test
    void isTokenValid_shouldReturnFalseForExpiredToken() {
        // Create a JwtUtil with 0ms expiration to produce an immediately expired token
        JwtUtil expiredJwtUtil = new JwtUtil(SECRET, 0);
        UserDetails userDetails = createUserDetails("alice");

        String token = expiredJwtUtil.generateToken(userDetails);

        assertFalse(expiredJwtUtil.isTokenValid(token, userDetails));
    }

    @Test
    void isTokenValid_shouldReturnFalseForMalformedToken() {
        UserDetails userDetails = createUserDetails("alice");

        assertFalse(jwtUtil.isTokenValid("not.a.valid.token", userDetails));
    }

    @Test
    void isTokenValid_shouldReturnFalseForTokenSignedWithDifferentKey() {
        JwtUtil otherJwtUtil = new JwtUtil("another-secret-key-that-is-also-256-bits-long!!", EXPIRATION_MS);
        UserDetails userDetails = createUserDetails("alice");

        String token = otherJwtUtil.generateToken(userDetails);

        assertFalse(jwtUtil.isTokenValid(token, userDetails));
    }

    @Test
    void generateToken_shouldProduceDifferentTokensForDifferentUsers() {
        UserDetails user1 = createUserDetails("user1");
        UserDetails user2 = createUserDetails("user2");

        String token1 = jwtUtil.generateToken(user1);
        String token2 = jwtUtil.generateToken(user2);

        assertNotEquals(token1, token2);
    }
}
