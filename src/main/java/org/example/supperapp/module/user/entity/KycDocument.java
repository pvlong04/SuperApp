package org.example.supperapp.module.user.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import org.example.supperapp.module.user.enums.DocumentType;
import org.example.supperapp.module.user.enums.KycStatus;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "kyc_documents", indexes = {
        @Index(name = "idx_kyc_user", columnList = "user_id"),
        @Index(name = "idx_kyc_status", columnList = "status")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class KycDocument {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    @Column(name = "user_id", nullable = false)
    UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "document_type", nullable = false, length = 10)
    DocumentType documentType;

    @Column(name = "front_image_url", nullable = false, length = 500)
    String frontImageUrl;

    @Column(name = "back_image_url", length = 500)
    String backImageUrl;

    @Column(name = "selfie_url", nullable = false, length = 500)
    String selfieUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    @Builder.Default
    KycStatus status = KycStatus.PENDING;

    @Column(name = "reject_reason", length = 500)
    String rejectReason;

    @Column(name = "reviewed_by")
    UUID reviewedBy;

    @Column(name = "reviewed_at")
    LocalDateTime reviewedAt;

    @Column(name = "created_at")
    LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}







