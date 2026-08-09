package com.example.ragchatbot.application.service;

import com.example.ragchatbot.application.dto.LoginRequest;
import com.example.ragchatbot.application.dto.LoginResponse;
import com.example.ragchatbot.application.dto.RegisterRequest;
import com.example.ragchatbot.application.dto.RegisterResponse;
import com.example.ragchatbot.domain.entity.User;
import com.example.ragchatbot.domain.exception.ConflictException;
import com.example.ragchatbot.domain.exception.ValidationException;
import com.example.ragchatbot.infrastructure.persistence.UserRepository;
import com.example.ragchatbot.infrastructure.security.JwtUtil;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtUtil jwtUtil) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    public RegisterResponse register(RegisterRequest request) {
        validateRegistration(request);

        if (userRepository.existsByUsername(request.username())) {
            throw new ConflictException("Username already taken");
        }

        String passwordHash = passwordEncoder.encode(request.password());
        User user = new User(request.username(), passwordHash);
        User savedUser = userRepository.save(user);

        return new RegisterResponse(savedUser.getId(), savedUser.getUsername());
    }

    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByUsername(request.username())
                .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BadCredentialsException("Invalid credentials");
        }

        String token = jwtUtil.generateToken(user);
        long expiresIn = jwtUtil.getExpirationMs();

        return new LoginResponse(token, expiresIn);
    }

    private void validateRegistration(RegisterRequest request) {
        if (request.username() == null || request.username().length() < 3 || request.username().length() > 50) {
            throw new ValidationException("Username must be between 3 and 50 characters");
        }
        if (request.password() == null || request.password().length() < 8) {
            throw new ValidationException("Password must be at least 8 characters");
        }
    }
}
