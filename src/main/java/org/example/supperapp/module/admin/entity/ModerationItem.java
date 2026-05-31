package org.example.supperapp.module.admin.entity;

import jakarta.persistence.*;
import lombok.*;
import org.example.supperapp.module.admin.enums.ModerationItemType;
import org.example.supperapp.module.admin.enums.ModerationStatus;

import java.time.LocalDateTime;

@Entity
@Table(name = "moderation_items", indexes = {
        @Index(name = "idx_moderation_status", columnList = "status")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ModerationItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Enumerated(EnumType.STRING)
    @Column(name = "item_type", nullable = false, length = 15)
    private ModerationItemType itemType;
    @Column(name = "item_id", nullable = false)
    private Long itemId;
    @Column(length = 500)
    private String reason;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    @Builder.Default
    private ModerationStatus status = ModerationStatus.PENDING;
    @Column(name = "reviewer_id")
    private Long reviewerId;
    @Column(name = "review_note", length = 500)
    private String reviewNote;
    @Column(name = "created_at")
    private LocalDateTime createdAt;
    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
    }
}
