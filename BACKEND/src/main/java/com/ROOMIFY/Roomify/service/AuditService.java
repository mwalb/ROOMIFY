package com.ROOMIFY.Roomify.service;

import com.ROOMIFY.Roomify.model.AuditLog;
import com.ROOMIFY.Roomify.repository.AuditLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class AuditService {

    private static final Logger log = LoggerFactory.getLogger(AuditService.class);

    @Autowired
    private AuditLogRepository auditLogRepository;

    public void log(String action, String targetEntity, String targetId, String details) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String actorEmail = (auth != null) ? auth.getName() : "SYSTEM";
        String actorRole = (auth != null) ? auth.getAuthorities().toString() : "SYSTEM";

        AuditLog entry = new AuditLog(actorEmail, actorRole, action, targetEntity, targetId, details);
        auditLogRepository.save(entry);
        log.info("Audit event recorded: action={} targetEntity={} targetId={}", action, targetEntity, targetId);
    }
}
