package com.jobtrackr.service;

import com.jobtrackr.config.JwtService;
import com.jobtrackr.dto.LoginRequest;
import com.jobtrackr.dto.LoginResponse;
import com.jobtrackr.entity.User;
import com.jobtrackr.exception.ValidationException;
import com.jobtrackr.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, BCryptPasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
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

        String token = jwtService.generateToken(user.getId());



        // 4. wrap and return
        return new LoginResponse(token);
    }
}
