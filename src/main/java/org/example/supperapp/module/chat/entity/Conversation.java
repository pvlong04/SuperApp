package org.example.supperapp.module.chat.entity;

import jakarta.persistence.*;
import lombok.*;
import org.example.supperapp.common.audit.BaseEntity;
import org.example.supperapp.module.chat.enums.ConversationType;

@Entity
@Table(name = "conversations")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Conversation extends BaseEntity {
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    @Builder.Default
    private ConversationType type = ConversationType.DIRECT;
}
