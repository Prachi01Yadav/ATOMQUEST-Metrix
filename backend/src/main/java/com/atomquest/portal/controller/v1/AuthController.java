package com.atomquest.portal.controller.v1;

import com.atomquest.portal.config.InvalidJwtTokenException;
import com.atomquest.portal.config.JwtTokenProvider;
import com.atomquest.portal.dto.auth.LoginRequest;
import com.atomquest.portal.dto.auth.RefreshRequest;
import com.atomquest.portal.dto.auth.TokenResponse;
import com.atomquest.portal.dto.auth.UserResponse;
import com.atomquest.portal.model.User;
import com.atomquest.portal.repository.UserRepository;
import com.atomquest.portal.security.AtomQuestUserDetails;
import io.jsonwebtoken.Claims;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));

        if (!passwordEncoder.matches(request.getPassword(), user.getHashedPassword())) {
            throw new BadCredentialsException("Invalid email or password");
        }

        return buildTokenResponse(user);
    }

    @PostMapping("/refresh")
    public TokenResponse refresh(@Valid @RequestBody RefreshRequest request) {
        try {
            Claims claims = jwtTokenProvider.decodeToken(request.getRefreshToken());
            if (!jwtTokenProvider.isRefreshToken(claims)) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid token type");
            }

            UUID userId = jwtTokenProvider.getUserId(claims);
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));

            return buildTokenResponse(user);
        } catch (InvalidJwtTokenException ex) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid refresh token");
        }
    }

    @GetMapping("/me")
    @Transactional(readOnly = true)
    public UserResponse me(@AuthenticationPrincipal AtomQuestUserDetails userDetails) {
        if (userDetails == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
        }
        return toUserResponse(userDetails.getUser());
    }

    private TokenResponse buildTokenResponse(User user) {
        String role = user.getRole().getValue();
        return TokenResponse.builder()
                .accessToken(jwtTokenProvider.createAccessToken(user.getId(), role))
                .refreshToken(jwtTokenProvider.createRefreshToken(user.getId(), role))
                .tokenType("bearer")
                .build();
    }

    private UserResponse toUserResponse(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .role(user.getRole())
                .managerId(user.getManager() != null ? user.getManager().getId() : null)
                .department(user.getDepartment())
                .createdAt(user.getCreatedAt())
                .build();
    }
}
