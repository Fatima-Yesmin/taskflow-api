package com.taskmanagement.api.controllers;

import com.taskmanagement.api.dtos.ApiResponse;
import com.taskmanagement.api.dtos.UserResponse;
import com.taskmanagement.api.dtos.UserStatusUpdateRequest;
import com.taskmanagement.api.services.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/users")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {


    private final UserService userService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<UserResponse>>> getAllUsers() {
        List<UserResponse> users = userService.findAllUsers();
        return ResponseEntity.ok(ApiResponse.success(users, "All user records retrieved successfully"));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<UserResponse>> updateUserStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UserStatusUpdateRequest request) {

        UserResponse updatedUser = userService.changeUserStatus(id, request.getStatus());
        return ResponseEntity.ok(ApiResponse.success(updatedUser, "User status updated successfully"));
    }
}