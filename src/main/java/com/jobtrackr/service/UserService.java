package com.jobtrackr.service;

import com.jobtrackr.dto.RegisterResponse;
import com.jobtrackr.dto.UserRequest;
import com.jobtrackr.entity.User;
import com.jobtrackr.exception.DuplicateEmailException;
import com.jobtrackr.exception.ValidationException;
import com.jobtrackr.repository.UserRepository;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserService{
    private final UserRepository userRepository;
    private final BCryptPasswordEncoder encoder;


    public UserService(UserRepository userRepository, BCryptPasswordEncoder encoder) {
        this.userRepository = userRepository;
        this.encoder = encoder;
    }

    public RegisterResponse register(UserRequest request) {// no throw here

//        int x = 1/0;

        if(request.getName() == null || request.getName().isBlank()) {
            throw new ValidationException("Name field is missing");
        }

        if(request.getEmail() == null || request.getEmail().isBlank()) {
            throw new ValidationException("Email field is missing");
        }

        if(request.getPassword() == null || request.getPassword().isBlank()) {
            throw new ValidationException("Password field is missing");
        }

        User existing = userRepository.findByEmail(request.getEmail());

        if(existing != null) {
            throw new DuplicateEmailException("Email already registered");
        }

        String hashedPassword = encoder.encode(request.getPassword());

        User user = new User(null, request.getName(), request.getEmail(), hashedPassword, "12/9/2026");
        User savedUser =  userRepository.save(user);

        return new RegisterResponse("User registered");
    }
}
