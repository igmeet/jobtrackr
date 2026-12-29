package com.jobtrackr.service;

import com.jobtrackr.config.JwtService;
import com.jobtrackr.dto.*;
import com.jobtrackr.entity.RefreshToken;
import com.jobtrackr.entity.User;
import com.jobtrackr.exception.ValidationException;
import com.jobtrackr.repository.RefreshTokenRepository;
import com.jobtrackr.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Service
public class AuthService {

    private final Long refreshExpiration;
    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenRepository refreshTokenRepository;

    public AuthService(UserRepository userRepository,
                            BCryptPasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       @Value("${jwt.refresh-expiration}") Long refreshExpiration,
                       RefreshTokenRepository refreshTokenRepository) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshTokenRepository = refreshTokenRepository;
        this.refreshExpiration = refreshExpiration;
    }

    public LoginResponse login(LoginRequest request) {


        // validation for empty key and values
        if(request.email() == null || request.email().isBlank()) {
            throw new ValidationException("Email field is missing");
        }

        if(request.password() == null || request.password().isBlank()) {
            throw new ValidationException("Password field is missing");
        }

        // 1. find user by email
        Optional<User> optional = Optional.ofNullable(userRepository.findByEmail(request.email()));

        // 2. user nahi mila ya password galat → SAME error
        if (optional.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials!");
        }

        // 3. both ok → mint token
        User user = optional.get();

        if(!passwordEncoder.matches(request.password() , user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials!");
        }

        // generate random token string
        String refreshToken = UUID.randomUUID().toString();
        // checks expiry
        LocalDateTime expiresAt = LocalDateTime.now().plus(Duration.ofMillis(refreshExpiration));
        refreshTokenRepository.save(new RefreshToken(null, refreshToken, user.getId(), expiresAt));
        // generate access token
        String accessToken = jwtService.generateToken(user.getId());

        // 4. wrap and return
        return new LoginResponse(accessToken, refreshToken);
    }



    public RefreshResponse refresh(RefreshRequest request) {

        // validate : blank ? -> 400 dedo
        if(request.refreshToken() == null || request.refreshToken().isBlank()) {
            throw new ValidationException("Refresh Token is missing");
        }

//        findByToken(token) → row mili? -> nahi → 401 "Invalid refresh token!"
        RefreshToken refreshToken = refreshTokenRepository.findByToken(request.refreshToken());

        if(refreshToken == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid Refresh Token!");
        }

//        row expired? (expiresAt < abhi) -> 401
        if(refreshToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid Refresh Token!");
        }

        // refresh row mein userId = 4 → users table check: 4 zinda hai?
        if (userRepository.findById(refreshToken.getUserId()).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid Refresh Token!");
        }

        // if sab pass than -> NAYA access (15 min)
        String accessToken = jwtService.generateToken(refreshToken.getUserId());

        return new RefreshResponse(accessToken);
    }


    public LogoutResponse logout(RefreshRequest request) {

        // validate -> if blank what? -> token
        if(request.refreshToken() == null || request.refreshToken().isBlank()) {
            throw new ValidationException("Refresh Token is missing");
        }

        // findByToken
        RefreshToken refreshToken = refreshTokenRepository.findByToken(request.refreshToken());

        // delete if token exist
        if(refreshToken != null) {
          refreshTokenRepository.delete(refreshToken);
        }

        return new LogoutResponse("Logged Out Successfully!");
    }
}
