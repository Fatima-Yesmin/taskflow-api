package com.taskmanagement.api.services;

import com.taskmanagement.api.dtos.CommentRequest;
import com.taskmanagement.api.dtos.CommentResponse;
import com.taskmanagement.api.exceptions.ResourceNotFoundException;
import com.taskmanagement.api.models.Comment;
import com.taskmanagement.api.models.Task;
import com.taskmanagement.api.repositories.CommentRepository;
import com.taskmanagement.api.repositories.TaskRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class CommentService {

    @Autowired
    private CommentRepository commentRepository;

    @Autowired
    private TaskRepository taskRepository;

    // 1. Add Comment (Resolves authorUsername exclusively via isolated context string)
    public CommentResponse addComment(UUID taskId, CommentRequest request, String currentUsername) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found with ID: " + taskId));

        Comment comment = new Comment();
        comment.setContent(request.getContent());
        comment.setTask(task);
        comment.setAuthorUsername(currentUsername);

        Comment savedComment = commentRepository.save(comment);
        return mapToCommentResponse(savedComment);
    }

    // 2. Fetch all comments under a task
    public List<CommentResponse> getCommentsForTask(UUID taskId) {
        if (!taskRepository.existsById(taskId)) {
            throw new ResourceNotFoundException("Task not found with ID: " + taskId);
        }

        return commentRepository.findByTaskIdOrderByCreatedAtDesc(taskId).stream()
                .map(this::mapToCommentResponse)
                .collect(Collectors.toList());
    }

    private CommentResponse mapToCommentResponse(Comment comment) {
        return new CommentResponse(
                comment.getId(),
                comment.getContent(),
                comment.getAuthorUsername(),
                comment.getCreatedAt() // Populated automatically by @EnableJpaAuditing!
        );
    }
}