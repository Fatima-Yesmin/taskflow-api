package com.taskmanagement.api.listeners;

import com.taskmanagement.api.events.TaskAuditEvent;
import com.taskmanagement.api.models.AuditLog;
import com.taskmanagement.api.repositories.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
@Slf4j
public class TaskAuditListener {

    private final AuditLogRepository auditLogRepository;

    @EventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void handleTaskAuditEvent(TaskAuditEvent event) {
        String finalActor = event.getPerformedBy();

        if (finalActor == null || "SYSTEM_USER".equals(finalActor)) {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            finalActor = (auth != null && auth.isAuthenticated()) ? auth.getName() : "ANONYMOUS_SYSTEM";
        }

        AuditLog logRecord = AuditLog.builder()
                .action(event.getAction())
                .entityName(event.getEntityName())
                .entityId(event.getEntityId())
                .performedBy(finalActor)
                .timestamp(LocalDateTime.now())
                .build();

        auditLogRepository.save(logRecord);
        log.info("Audit log successfully written: [{}] on {} ID: {} by user: {}",
                event.getAction(), event.getEntityName(), event.getEntityId(), finalActor);
    }
}