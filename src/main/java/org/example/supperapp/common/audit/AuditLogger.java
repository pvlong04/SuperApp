package org.example.supperapp.common.audit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Centralized audit logger for cross-cutting audit trail concerns.
 * Can be injected into services to log business-critical operations.
 */
@Component
public class AuditLogger {

    private static final Logger log = LoggerFactory.getLogger(AuditLogger.class);

    /**
     * Log a generic audit event.
     */
    public void log(String action, String resourceType, UUID resourceId, String details) {
        log.info("AUDIT | action={} | resource={}:{} | details={}", action, resourceType, resourceId, details);
    }

    /**
     * Log a critical audit event (e.g., payment, role change, fraud).
     */
    public void logCritical(String action, String resourceType, UUID resourceId, String details) {
        log.warn("AUDIT_CRITICAL | action={} | resource={}:{} | details={}", action, resourceType, resourceId, details);
    }
}
