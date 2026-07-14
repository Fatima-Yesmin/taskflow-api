package com.taskmanagement.api.services;

import com.taskmanagement.api.dtos.TaskRequest;
import com.taskmanagement.api.dtos.TaskResponse;
import com.taskmanagement.api.dtos.UpdateTaskRequest;
import com.taskmanagement.api.enums.TaskPriority;
import com.taskmanagement.api.enums.TaskStatus;
import com.taskmanagement.api.events.TaskAuditEvent;
import com.taskmanagement.api.models.Task;
import com.taskmanagement.api.repositories.TaskRepository;
import com.taskmanagement.api.repositories.UserRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.taskmanagement.api.exceptions.ResourceNotFoundException;
import com.taskmanagement.api.exceptions.InvalidWorkflowTransitionException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class TaskService {

    private final TaskRepository taskRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public Page<TaskResponse> getAllTasks(TaskStatus status, TaskPriority priority, UUID ownerId, int page, int size, String[] sort) {
        log.debug("Executing paginated task fetch. Filters -> Status: {}, Priority: {}, Owner: {}", status, priority, ownerId);

        Sort.Direction direction = Sort.Direction.DESC;
        String sortField = "createdAt";
        if (sort != null && sort.length > 0) {
            if (sort.length > 1) direction = Sort.Direction.fromString(sort[1]);
            sortField = sort[0];
        }

        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortField));
        Specification<Task> spec = (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) predicates.add(criteriaBuilder.equal(root.get("status"), status));
            if (priority != null) predicates.add(criteriaBuilder.equal(root.get("priority"), priority));
            if (ownerId != null) predicates.add(criteriaBuilder.equal(root.get("owner").get("id"), ownerId));
            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };

        return taskRepository.findAll(spec, pageable).map(task -> new TaskResponse(
                task.getId(), task.getTitle(), task.getDescription(), task.getStatus(), task.getPriority(),
                task.getOwner() != null ? task.getOwner().getUsername() : "SYSTEM", task.getCreatedAt(), task.getUpdatedAt()
        ));
    }

    @Transactional
    public TaskResponse createTask(TaskRequest taskRequest, String username) {
        log.info("Processing creation request for task title: '{}' by user: '{}'", taskRequest.getTitle(), username);

        com.taskmanagement.api.models.User owner = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found with username: " + username));

        Task task = new Task();
        task.setTitle(taskRequest.getTitle());
        task.setDescription(taskRequest.getDescription());

        // Convert the validated incoming priority String to its corresponding Enum type
        task.setPriority(TaskPriority.valueOf(taskRequest.getPriority().toUpperCase()));

        // Restrict creation lifecycles: Forcibly drive workflows to start as PENDING on creation
        task.setStatus(TaskStatus.PENDING);

        task.setOwner(owner);

        Task savedTask = taskRepository.save(task);

        eventPublisher.publishEvent(new TaskAuditEvent("CREATE", "Task", savedTask.getId(), username));

        return new TaskResponse(
                savedTask.getId(), savedTask.getTitle(), savedTask.getDescription(), savedTask.getStatus(),
                savedTask.getPriority(), savedTask.getOwner().getUsername(), savedTask.getCreatedAt(), savedTask.getUpdatedAt()
        );
    }

    @Transactional
    public TaskResponse updateTask(UUID id, UpdateTaskRequest updateTaskRequest) {
        log.info("Processing full modifications update request for task ID: {}", id);

        Task task = taskRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found with ID: " + id));

        // Apply modifications
        if (updateTaskRequest.getTitle() != null) task.setTitle(updateTaskRequest.getTitle());
        if (updateTaskRequest.getDescription() != null) task.setDescription(updateTaskRequest.getDescription());
        if (updateTaskRequest.getPriority() != null) task.setPriority(updateTaskRequest.getPriority());
        if (updateTaskRequest.getStatus() != null) task.setStatus(updateTaskRequest.getStatus());

        Task updatedTask = taskRepository.save(task);

        // Fire your audit lifecycle event
        eventPublisher.publishEvent(new TaskAuditEvent("UPDATE", "Task", updatedTask.getId(), "SYSTEM_USER"));

        // FIX: Return a strict TaskResponse mapping back to the client instead of a vague Map
        return new TaskResponse(
                updatedTask.getId(),
                updatedTask.getTitle(),
                updatedTask.getDescription(),
                updatedTask.getStatus(),
                updatedTask.getPriority(),
                updatedTask.getOwner() != null ? updatedTask.getOwner().getUsername() : "SYSTEM",
                updatedTask.getCreatedAt(),
                updatedTask.getUpdatedAt()
        );
    }

    @Transactional
    public TaskResponse updateTaskStatus(UUID id, com.taskmanagement.api.enums.TaskStatus targetStatus, String actorUsername) {
        log.info("Attempting workflow status transition for task ID: {} to status: {} by user: {}", id, targetStatus, actorUsername);

        Task task = taskRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found with ID: " + id));

        if (!task.getStatus().isValidTransition(targetStatus)) {
            throw new InvalidWorkflowTransitionException(
                    "Invalid state transition: Cannot move task from " + task.getStatus() + " to " + targetStatus);
        }

        if (targetStatus == com.taskmanagement.api.enums.TaskStatus.APPROVED || targetStatus == com.taskmanagement.api.enums.TaskStatus.REJECTED) {
            boolean isAdmin = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
            if (!isAdmin) {
                throw new AccessDeniedException("Only administrators hold authorization to approve or reject tasks.");
            }
        }

        task.setStatus(targetStatus);
        Task updatedTask = taskRepository.save(task);

        eventPublisher.publishEvent(new TaskAuditEvent("STATUS_CHANGE", "Task", updatedTask.getId(), actorUsername));

        return new TaskResponse(
                updatedTask.getId(), updatedTask.getTitle(), updatedTask.getDescription(), updatedTask.getStatus(),
                updatedTask.getPriority(), updatedTask.getOwner() != null ? updatedTask.getOwner().getUsername() : null,
                updatedTask.getCreatedAt(), updatedTask.getUpdatedAt()
        );
    }

    @Transactional
    public void deleteTask(UUID id) {
        log.warn("Processing removal deletion request for task ID: {}", id);
        Task task = taskRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Task not found with ID: " + id));

        taskRepository.delete(task);
        eventPublisher.publishEvent(new TaskAuditEvent("DELETE", "Task", id, "SYSTEM_USER"));
    }
}