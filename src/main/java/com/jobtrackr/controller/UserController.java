package com.jobtrackr.controller;

import com.jobtrackr.dto.*;
import com.jobtrackr.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/api/v1/users")
    public ResponseEntity<RegisterResponse> register(@RequestBody UserRequest request) {
         RegisterResponse result = userService.register(request);
         return ResponseEntity.status(201).body(result);
    }

    @GetMapping("/api/v1/users/{id}")
    public ResponseEntity<UserResponse> getUser(@PathVariable Long id, @AuthenticationPrincipal Long currentUserId) {
        UserResponse result = userService.getUserById(id, currentUserId);
        return ResponseEntity.status(200).body(result);
    }

    @GetMapping("/api/v1/users")
    public ResponseEntity<List<UserResponse>> getAll(@AuthenticationPrincipal Long currentUserId) {
        List<UserResponse> result = userService.getAllUser(currentUserId);
        return ResponseEntity.status(200).body(result);
    }

    @PutMapping("/api/v1/users/{id}")
    public ResponseEntity<UserResponse> updateUser(@PathVariable Long id,
                                                   @AuthenticationPrincipal Long currentUserId,
                                                   @RequestBody UserUpdateRequest request) {
        UserResponse result = userService.updateUser(id, currentUserId, request);
        return ResponseEntity.status(200).body(result);
    }

    @PutMapping("/api/v1/users/{id}/password")
    public ResponseEntity<ChangePasswordResponse> changePassword(
            @PathVariable Long id,
            @AuthenticationPrincipal Long currentUserId,
            @RequestBody ChangePasswordRequest request) {
        ChangePasswordResponse result = userService.updatePassword(id, currentUserId, request);
        return ResponseEntity.status(200).body(result);
    }

    @DeleteMapping("/api/v1/users/{id}")
    public ResponseEntity<DeleteUserResponse> deleteAccount(@PathVariable Long id, @AuthenticationPrincipal Long currentUserId) {
        DeleteUserResponse result = userService.deleteAccount(id, currentUserId);
        return ResponseEntity.status(200).body(result);
    }
}
