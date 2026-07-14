package com.taskmanagement.api.controllers;

import com.taskmanagement.api.dtos.ApiResponse;
import com.taskmanagement.api.dtos.TaskRequest;
import com.taskmanagement.api.dtos.TaskResponse;
import com.taskmanagement.api.dtos.UpdateTaskRequest;
import com.taskmanagement.api.services.TaskService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/tasks")
@RequiredArgsConstructor
public class TaskController {

    private final TaskService taskService;

    @PostMapping
    public ResponseEntity<ApiResponse<TaskResponse>> createTask(
            @Valid @RequestBody TaskRequest taskRequest,
            @AuthenticationPrincipal UserDetails userDetails) {

        TaskResponse response = taskService.createTask(taskRequest, userDetails.getUsername());
        return new ResponseEntity<>(
                ApiResponse.success(response, "Task created successfully"),
                HttpStatus.CREATED
        );
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @taskSecurityEvaluator.isOwner(authentication, #id)")
    public ResponseEntity<ApiResponse<TaskResponse>> updateTask(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateTaskRequest updateTaskRequest) {

        TaskResponse response = taskService.updateTask(id, updateTaskRequest);

        return ResponseEntity.ok(ApiResponse.success(response, "Task updated successfully"));
    }
    @GetMapping
    public ResponseEntity<ApiResponse<Page<TaskResponse>>> getAllTasks(
            @RequestParam(required = false) com.taskmanagement.api.enums.TaskStatus status,
            @RequestParam(required = false) com.taskmanagement.api.enums.TaskPriority priority,
            @RequestParam(required = false) UUID ownerId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt,desc") String[] sort) {

        Page<TaskResponse> response = taskService.getAllTasks(status, priority, ownerId, page, size, sort);
        return ResponseEntity.ok(ApiResponse.success(response, "Tasks retrieved successfully"));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN') or @taskSecurityEvaluator.isOwner(authentication, #id)")
    public ResponseEntity<ApiResponse<TaskResponse>> updateTaskStatus(
            @PathVariable UUID id,
            @RequestParam com.taskmanagement.api.enums.TaskStatus status,
            @AuthenticationPrincipal UserDetails userDetails) {

        TaskResponse response = taskService.updateTaskStatus(id, status, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(response, "Task status updated successfully"));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @taskSecurityEvaluator.isOwner(authentication, #id)")
    public ResponseEntity<ApiResponse<Void>> deleteTask(@PathVariable UUID id) {
        taskService.deleteTask(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Task deleted successfully"));
    }
}