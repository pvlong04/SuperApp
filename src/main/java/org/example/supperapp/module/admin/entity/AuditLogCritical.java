package org.example.supperapp.module.admin.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "audit_log_critical", indexes = {
        @Index(name = "idx_audit_critical_actor", columnList = "actor_id"),
        @Index(name = "idx_audit_critical_resource", columnList = "resource_type, resource_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditLogCritical {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "actor_id", nullable = false)
    private Long actorId;
    @Column(name = "action", nullable = false, length = 100)
    private String action;
    @Column(name = "resource_type", length = 50)
    private String resourceType;
    @Column(name = "resource_id")
    private Long resourceId;
    @Column(name = "old_value_json", columnDefinition = "JSON")
    private String oldValueJson;
    @Column(name = "new_value_json", columnDefinition = "JSON")
    private String newValueJson;
    @Column(name = "ip_address", length = 45)
    private String ipAddress;
    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
    }
}
