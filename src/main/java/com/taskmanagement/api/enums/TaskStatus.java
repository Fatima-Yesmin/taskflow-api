package com.taskmanagement.api.enums;

import java.util.List;
import java.util.Map;

public enum TaskStatus {
    PENDING,
    IN_PROGRESS,
    COMPLETED,
    APPROVED,
    REJECTED;

    private static final Map<TaskStatus, List<TaskStatus>> VALID_TRANSITIONS = Map.of(
            PENDING, List.of(IN_PROGRESS, COMPLETED),
            IN_PROGRESS, List.of(COMPLETED),
            COMPLETED, List.of(APPROVED, REJECTED),
            APPROVED, List.of(),
            REJECTED, List.of(PENDING)
    );

    public boolean isValidTransition(TaskStatus targetStatus) {
        if (this == targetStatus) {
            return true;
        }
        List<TaskStatus> allowedTargets = VALID_TRANSITIONS.get(this);
        return allowedTargets != null && allowedTargets.contains(targetStatus);
    }
}