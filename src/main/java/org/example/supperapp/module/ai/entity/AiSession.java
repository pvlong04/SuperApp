package org.example.supperapp.module.ai.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import org.example.supperapp.module.ai.enums.AiSessionStatus;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity @Table(name = "ai_sessions", indexes = {@Index(name = "idx_ai_sessions_user", columnList = "user_id")})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class AiSession {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(name = "user_id", nullable = false) private UUID userId;
    @Column(length = 200) private String topic;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 10) @Builder.Default private AiSessionStatus status = AiSessionStatus.ACTIVE;
    @Column(name = "created_at") private LocalDateTime createdAt;
    @Column(name = "closed_at") private LocalDateTime closedAt;
    @PrePersist protected void onCreate() { if (createdAt == null) createdAt = LocalDateTime.now(); }
}






