package com.jobtrackr.controller;

import com.jobtrackr.dto.RegisterResponse;
import com.jobtrackr.dto.UserRequest;
import com.jobtrackr.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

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
}
