package com.jobtrackr.service;

import com.jobtrackr.dto.RegisterResponse;
import com.jobtrackr.dto.UserRequest;
import com.jobtrackr.dto.UserResponse;
import com.jobtrackr.dto.UserUpdateRequest;
import com.jobtrackr.entity.User;
import com.jobtrackr.exception.DuplicateEmailException;
import com.jobtrackr.exception.ForbiddenException;
import com.jobtrackr.exception.NotFoundException;
import com.jobtrackr.exception.ValidationException;
import com.jobtrackr.repository.UserRepository;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class UserService{
    private final UserRepository userRepository;
    private final BCryptPasswordEncoder encoder;


    public UserService(UserRepository userRepository, BCryptPasswordEncoder encoder) {
        this.userRepository = userRepository;
        this.encoder = encoder;
    }

    // post
    public RegisterResponse register(UserRequest request) {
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

        User user = new User(null, request.getName(), request.getEmail(), hashedPassword, LocalDateTime.now());
        userRepository.save(user);

        return new RegisterResponse("User registered");
    }


    // get by id
    public UserResponse getUserById(Long id, Long currentUserId) {
        Optional<User> result = userRepository.findById(id);

        if(!currentUserId.equals(id)) {
            throw new ForbiddenException("Access denied -> You only can access your data");
        }

        if(result.isEmpty()) {
            throw new NotFoundException("User not found");
        }

        User user = result.get();
        return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getCreatedAt());
    }

    // getAll
    public List<UserResponse> getAllUser() {
        List<User> allUsers = userRepository.findAll();

        List<UserResponse> result = new ArrayList<>();

        for(User u : allUsers) {
            result.add(new UserResponse(u.getId(), u.getName(), u.getEmail(), u.getCreatedAt()));
        }
        return result;
    }

    // update by id
    public UserResponse updateUser(Long id, Long currentUserId, UserUpdateRequest request) {
        if (request.name() == null || request.name().isBlank()) {
            throw new ValidationException("Name field is missing");
        }

        if (request.email() == null || request.email().isBlank()) {
            throw new ValidationException("Email field is missing");
        }

        if (!currentUserId.equals(id)) {
            throw new ForbiddenException("Access denied -> You only can access your data");
        }

        Optional<User> result = userRepository.findById(id);

        if (result.isEmpty()) {
            throw new NotFoundException("User not found");
        }

        User existing = userRepository.findByEmail(request.email());

        if (existing != null && !existing.getId().equals(currentUserId)) {
            throw new DuplicateEmailException("Email already registered");
        }

        User user = result.get();
        user.setName(request.name());
        user.setEmail(request.email());
        userRepository.save(user);
        return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getCreatedAt());
    }
}

