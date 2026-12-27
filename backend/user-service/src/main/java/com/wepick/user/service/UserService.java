package com.wepick.user.service;

import com.wepick.user.dto.RegisterRequest;
import com.wepick.user.dto.UserResponse;
import com.wepick.user.entity.User;
import com.wepick.user.exception.DuplicateEmailException;
import com.wepick.user.exception.InvalidPasswordException;
import com.wepick.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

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

    @Transactional
    public UserResponse register(RegisterRequest request) {

        // 1. Normalize the email
        String email = request.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        // 2. Check for duplicate email
        if (userRepository.existsByEmail(email)) {
            throw new DuplicateEmailException(
                    "Email is already registered"
            );
        }

        // 3. Validate BCrypt password byte limit
        if (request.getPassword()
                .getBytes(StandardCharsets.UTF_8).length > 72) {

            throw new InvalidPasswordException(
                    "Password must not exceed 72 bytes"
            );
        }

        // 4. Hash the password
        String hashedPassword = passwordEncoder.encode(
                request.getPassword()
        );

        // 5. Convert DTO into Entity
        User user = User.builder()
                .name(request.getName().trim())
                .email(email)
                .passwordHash(hashedPassword)
                .phone(request.getPhone())
                .role(request.getRole())
                .build();

        // 6. Save the user
        User savedUser = userRepository.save(user);

        // 7. Convert Entity into Response DTO
        return mapToResponse(savedUser);
    }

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