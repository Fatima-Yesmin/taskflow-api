package com.taskmanagement.api.controllers;

import com.taskmanagement.api.dtos.ApiResponse;
import com.taskmanagement.api.dtos.UserResponse;
import com.taskmanagement.api.services.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    @Autowired
    private UserService userService;

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserResponse>> getMyProfile(@AuthenticationPrincipal UserDetails currentUser) {
        UserResponse profile = userService.findByUsername(currentUser.getUsername());
        return ResponseEntity.ok(ApiResponse.success(profile, "Profile loaded successfully!"));
    }
}