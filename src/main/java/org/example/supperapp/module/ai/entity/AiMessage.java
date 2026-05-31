package org.example.supperapp.module.ai.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import org.example.supperapp.module.ai.enums.AiMessageRole;
import java.time.LocalDateTime;

@Entity @Table(name = "ai_messages", indexes = {@Index(name = "idx_ai_messages_session", columnList = "session_id")})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class AiMessage {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "session_id", nullable = false) private Long sessionId;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 10) private AiMessageRole role;
    @Column(nullable = false, columnDefinition = "TEXT") private String content;
    @Column(name = "token_count") private Integer tokenCount;
    @Column(name = "created_at") private LocalDateTime createdAt;
    @PrePersist protected void onCreate() { if (createdAt == null) createdAt = LocalDateTime.now(); }
}





