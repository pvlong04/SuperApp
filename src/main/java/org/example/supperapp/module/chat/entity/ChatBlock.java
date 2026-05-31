package org.example.supperapp.module.chat.entity;

import jakarta.persistence.*;
import lombok.*;

import java.io.Serializable;
import java.time.LocalDateTime;

@Entity
@Table(name = "chat_blocks")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@IdClass(ChatBlock.ChatBlockId.class)
public class ChatBlock {
    @Id
    @Column(name = "blocker_id")
    private Long blockerId;
    @Id
    @Column(name = "blocked_id")
    private Long blockedId;
    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @EqualsAndHashCode
    public static class ChatBlockId implements Serializable {
        private Long blockerId;
        private Long blockedId;
    }
}
