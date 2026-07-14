package com.taskmanagement.api.controllers;

import com.taskmanagement.api.dtos.ApiResponse;
import com.taskmanagement.api.dtos.CommentRequest;
import com.taskmanagement.api.dtos.CommentResponse;
import com.taskmanagement.api.services.CommentService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/tasks/{taskId}/comments")
public class CommentController {

    @Autowired
    private CommentService commentService;


    @PostMapping
    @PreAuthorize("hasRole('ADMIN') or @taskSecurityEvaluator.isOwner(authentication, #taskId)")
    public ResponseEntity<ApiResponse<CommentResponse>> addComment(
            @PathVariable UUID taskId,
            @Valid @RequestBody CommentRequest request,
            @AuthenticationPrincipal UserDetails currentUser) {

        CommentResponse response = commentService.addComment(taskId, request, currentUser.getUsername());
        return new ResponseEntity<>(
                ApiResponse.success(response, "Comment added successfully."),
                HttpStatus.CREATED
        );
    }


    @GetMapping
    @PreAuthorize("hasRole('ADMIN') or @taskSecurityEvaluator.isOwner(authentication, #taskId)")
    public ResponseEntity<ApiResponse<List<CommentResponse>>> getComments(@PathVariable UUID taskId) {
        List<CommentResponse> responses = commentService.getCommentsForTask(taskId);
        return ResponseEntity.ok(ApiResponse.success(responses, "Comments fetched successfully."));
    }
}