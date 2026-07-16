package org.example.supperapp.module.admin.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import java.time.LocalDateTime;
import java.util.UUID;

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
@FieldDefaults(level = AccessLevel.PRIVATE)
public class AuditLogCritical {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;
    @Column(name = "actor_id", nullable = false)
    UUID actorId;
    @Column(name = "action", nullable = false, length = 100)
    String action;
    @Column(name = "resource_type", length = 50)
    String resourceType;
    @Column(name = "resource_id")
    UUID resourceId;
    @Column(name = "old_value_json", columnDefinition = "JSON")
    String oldValueJson;
    @Column(name = "new_value_json", columnDefinition = "JSON")
    String newValueJson;
    @Column(name = "ip_address", length = 45)
    String ipAddress;
    @Column(name = "created_at")
    LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
    }
}






