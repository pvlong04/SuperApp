package org.example.supperapp.module.chat.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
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
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ChatBlock {
    @Id
    @Column(name = "blocker_id")
    Long blockerId;
    @Id
    @Column(name = "blocked_id")
    Long blockedId;
    @Column(name = "created_at")
    LocalDateTime createdAt;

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
        Long blockerId;
        Long blockedId;
    }
}





