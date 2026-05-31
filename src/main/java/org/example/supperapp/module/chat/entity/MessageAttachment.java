package org.example.supperapp.module.chat.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "message_attachments")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MessageAttachment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "message_id", nullable = false)
    private Long messageId;
    @Column(name = "file_url", nullable = false, length = 500)
    private String fileUrl;
    @Column(name = "file_name", length = 200)
    private String fileName;
    @Column(name = "file_size")
    private Long fileSize;
    @Column(name = "mime_type", length = 100)
    private String mimeType;
    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
    }
}
