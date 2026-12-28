package com.jobtrackr.service;

import com.jobtrackr.dto.*;
import com.jobtrackr.entity.User;
import com.jobtrackr.exception.*;
import com.jobtrackr.repository.UserRepository;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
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

        User user = new User(null, request.getName(), request.getEmail(), hashedPassword, LocalDateTime.now(), "USER");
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
    public List<UserResponse> getAllUser(Long currentUserId) {

        // row nikaldi current user ki
        Optional<User> result = userRepository.findById(currentUserId);

        // checks if user is empty
        if(result.isEmpty()) {
            throw new ForbiddenException("Access Admin Allowed only");
        }

        // give value of user if present
        User user = result.get();

        // checking role, literal in front bcz value are already null we dont want null values to go to .equals()
        if (!"ADMIN".equals(user.getRole())) {
            throw new ForbiddenException("Admins only");
        }

        List<User> allUsers = userRepository.findAll();

        List<UserResponse> listUser = new ArrayList<>();

        for(User u : allUsers) {
            listUser.add(new UserResponse(u.getId(), u.getName(), u.getEmail(), u.getCreatedAt()));
        }
        return listUser;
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

    // change password -> put id
    public ChangePasswordResponse updatePassword(Long id, Long currentUserId, ChangePasswordRequest request) {
        if (request.oldPassword() == null || request.oldPassword().isBlank()) {
            throw new ValidationException("Old Entered Password Is Missing");
        }

        if (request.newPassword() == null || request.newPassword().isBlank()) {
            throw new ValidationException("New Entered Password Is Missing");
        }

        if (!currentUserId.equals(id)) {
            throw new ForbiddenException("Access denied -> You only can access your data");
        }

        Optional<User> result = userRepository.findById(id);

        if (result.isEmpty()) {
            throw new NotFoundException("User not found");
        }

        User user = result.get();
        if (!encoder.matches(request.oldPassword(), user.getPasswordHash())) {
            throw new InvalidOldPasswordException("Old Password Is Incorrect");
        }
        user.setPasswordHash(encoder.encode(request.newPassword()));
        userRepository.save(user);
        return new ChangePasswordResponse("Password Changed Successfully");
    }

    // delete user
    public DeleteUserResponse deleteAccount(Long id, Long currentUserId) {
        if (!currentUserId.equals(id)) {
            throw new ForbiddenException("Access denied -> You only can access your data");
        }

        Optional<User> result = userRepository.findById(id);

        if (result.isEmpty()) {
            throw new NotFoundException("User not found");
        }

        User user = result.get();
        userRepository.delete(user);
        return new DeleteUserResponse("User Deleted Successfully");
    }
}

