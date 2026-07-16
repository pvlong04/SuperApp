package org.example.supperapp.module.session.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import org.example.supperapp.module.session.enums.OtpPurpose;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "otp_records", indexes = {
        @Index(name = "idx_otp_phone_purpose", columnList = "phone, purpose")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class OtpRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    @Column(nullable = false, length = 20)
    String phone;

    @Column(name = "code_hash", nullable = false)
    String codeHash;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    OtpPurpose purpose;

    @Column(nullable = false)
    @Builder.Default
    Integer attempts = 0;

    @Column(nullable = false)
    @Builder.Default
    Boolean verified = false;

    @Column(name = "expires_at", nullable = false)
    LocalDateTime expiresAt;

    @Column(name = "created_at")
    LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}






