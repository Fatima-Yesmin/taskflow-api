package com.taskmanagement.api.events;

import lombok.Getter;
import java.util.UUID;

@Getter
public class TaskAuditEvent {
    private final String action;
    private final String entityName;
    private final UUID entityId;
    private final String performedBy;

    public TaskAuditEvent(String action, String entityName, UUID entityId, String performedBy) {
        this.action = action;
        this.entityName = entityName;
        this.entityId = entityId;
        this.performedBy = performedBy;
    }
}