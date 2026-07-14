package com.taskmanagement.api.security;

import com.taskmanagement.api.repositories.TaskRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component("taskSecurityEvaluator")
@RequiredArgsConstructor
public class TaskSecurityEvaluator {

    private final TaskRepository taskRepository;

    public boolean isOwner(Authentication authentication, UUID taskId) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return false;
        }
        String currentUsername = authentication.getName();
        return taskRepository.findById(taskId)
                .map(task -> task.getOwner() != null && task.getOwner().getUsername().equals(currentUsername))
                .orElse(false);
    }
}