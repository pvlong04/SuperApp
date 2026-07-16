package org.example.supperapp.module.chat.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "message_attachments")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class MessageAttachment {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;
    @Column(name = "message_id", nullable = false)
    UUID messageId;
    @Column(name = "file_url", nullable = false, length = 500)
    String fileUrl;
    @Column(name = "file_name", length = 200)
    String fileName;
    @Column(name = "file_size")
    Long fileSize;
    @Column(name = "mime_type", length = 100)
    String mimeType;
    @Column(name = "created_at")
    LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
    }
}






