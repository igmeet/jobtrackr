package com.jobtrackr.controller;

import com.jobtrackr.dto.StatusResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HelloController {

    @GetMapping("/api/v1/hello")
    public String greeting() {
        return "Hello";
    }

    @GetMapping("/api/v1/status")
    public ResponseEntity<StatusResponse> status(){
        StatusResponse response = new StatusResponse("UP", "JobTrackr");
        return ResponseEntity.status(200).body(response);
    }
}