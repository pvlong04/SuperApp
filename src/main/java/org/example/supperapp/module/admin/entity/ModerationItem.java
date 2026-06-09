package org.example.supperapp.module.admin.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import org.example.supperapp.module.admin.enums.ModerationItemType;
import org.example.supperapp.module.admin.enums.ModerationStatus;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "moderation_items", indexes = {
        @Index(name = "idx_moderation_status", columnList = "status")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ModerationItem {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;
    @Enumerated(EnumType.STRING)
    @Column(name = "item_type", nullable = false, length = 15)
    ModerationItemType itemType;
    @Column(name = "item_id", nullable = false)
    UUID itemId;
    @Column(length = 500)
    String reason;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    @Builder.Default
    ModerationStatus status = ModerationStatus.PENDING;
    @Column(name = "reviewer_id")
    UUID reviewerId;
    @Column(name = "review_note", length = 500)
    String reviewNote;
    @Column(name = "created_at")
    LocalDateTime createdAt;
    @Column(name = "reviewed_at")
    LocalDateTime reviewedAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
    }
}






