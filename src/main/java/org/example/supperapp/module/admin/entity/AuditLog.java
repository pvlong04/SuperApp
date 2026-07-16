package org.example.supperapp.module.admin.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "audit_logs", indexes = {
        @Index(name = "idx_audit_logs_user", columnList = "user_id"),
        @Index(name = "idx_audit_logs_created", columnList = "created_at")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class AuditLog {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;
    @Column(name = "user_id")
    UUID userId;
    @Column(nullable = false, length = 100)
    String action;
    @Column(name = "entity_type", length = 50)
    String entityType;
    @Column(name = "entity_id")
    UUID entityId;
    @Column(name = "details_json", columnDefinition = "JSON")
    String detailsJson;
    @Column(name = "ip_address", length = 45)
    String ipAddress;
    @Column(name = "user_agent", length = 500)
    String userAgent;
    @Column(name = "created_at")
    LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
    }
}






