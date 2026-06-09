package org.example.supperapp.module.notification.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "notifications", indexes = {
        @Index(name = "idx_notifications_user", columnList = "user_id"),
        @Index(name = "idx_notifications_read", columnList = "user_id, is_read")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Notification {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;
    @Column(name = "user_id", nullable = false)
    UUID userId;
    @Column(nullable = false, length = 200)
    String title;
    @Column(nullable = false, columnDefinition = "TEXT")
    String body;
    @Column(length = 50)
    String category;
    @Column(name = "ref_type", length = 50)
    String refType;
    @Column(name = "ref_id")
    UUID refId;
    @Column(name = "is_read", nullable = false)
    @Builder.Default
    Boolean isRead = false;
    @Column(name = "read_at")
    LocalDateTime readAt;
    @Column(name = "created_at")
    LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
    }
}






