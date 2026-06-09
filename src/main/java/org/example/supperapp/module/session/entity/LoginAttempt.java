package org.example.supperapp.module.session.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "login_attempts", indexes = {
        @Index(name = "idx_login_attempts_identifier_time", columnList = "identifier, attempted_at")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class LoginAttempt {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    @Column(nullable = false)
    String identifier;

    @Column(name = "ip_address", length = 45)
    String ipAddress;

    Boolean success;

    @Column(name = "failure_reason", length = 100)
    String failureReason;

    @Column(name = "attempted_at", nullable = false)
    LocalDateTime attemptedAt;

    @PrePersist
    protected void onCreate() {
        if (attemptedAt == null) {
            attemptedAt = LocalDateTime.now();
        }
    }
}






