package com.wepick.user.service;

import com.wepick.user.dto.AuthResponse;
import com.wepick.user.dto.LoginRequest;
import com.wepick.user.dto.RegisterRequest;
import com.wepick.user.dto.UserResponse;

import com.wepick.user.entity.User;

import com.wepick.user.exception.DuplicateEmailException;
import com.wepick.user.exception.InvalidPasswordException;

import com.wepick.user.repository.UserRepository;
import com.wepick.user.security.JwtService;

import lombok.RequiredArgsConstructor;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;

    private final PasswordEncoder passwordEncoder;

    private final AuthenticationManager authenticationManager;

    private final JwtService jwtService;

    // 1. Register user

    @Transactional
    public UserResponse register(RegisterRequest request) {

        String email = normalizeEmail(request.getEmail());

        if (userRepository.existsByEmail(email)) {

            throw new DuplicateEmailException(
                    "Email is already registered"
            );
        }

        if (request.getPassword()
                .getBytes(StandardCharsets.UTF_8).length > 72) {

            throw new InvalidPasswordException(
                    "Password must not exceed 72 bytes"
            );
        }

        String hashedPassword = passwordEncoder.encode(
                request.getPassword()
        );

        User user = User.builder()
                .name(request.getName().trim())
                .email(email)
                .passwordHash(hashedPassword)
                .phone(request.getPhone())
                .role(request.getRole())
                .build();

        User savedUser = userRepository.save(user);

        return mapToResponse(savedUser);
    }

    // 2. Login user

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {

        String email = normalizeEmail(request.getEmail());

        // Validate BCrypt byte limit

        if (request.getPassword()
                .getBytes(StandardCharsets.UTF_8).length > 72) {

            throw new BadCredentialsException(
                    "Invalid email or password"
            );
        }

        // Authenticate credentials

        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        email,
                        request.getPassword()
                )
        );

        // Retrieve database user

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new BadCredentialsException(
                                "Invalid email or password"
                        )
                );

        // Generate signed JWT

        String token = jwtService.generateToken(user);

        // Build login response

        return AuthResponse.builder()
                .token(token)
                .tokenType("Bearer")
                .expiresIn(
                        jwtService.getExpirationInSeconds()
                )
                .user(mapToResponse(user))
                .build();
    }

    // 3. Get authenticated user profile

    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(String email) {

        User user = userRepository
                .findByEmail(normalizeEmail(email))
                .orElseThrow(() ->
                        new UsernameNotFoundException(
                                "User not found"
                        )
                );

        return mapToResponse(user);
    }

    // 4. Normalize email

    private String normalizeEmail(String email) {

        return email.trim()
                .toLowerCase(Locale.ROOT);
    }

    // 5. Entity to DTO mapping

    private UserResponse mapToResponse(User user) {

        return UserResponse.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .phone(user.getPhone())
                .role(user.getRole())
                .createdAt(user.getCreatedAt())
                .build();
    }
}