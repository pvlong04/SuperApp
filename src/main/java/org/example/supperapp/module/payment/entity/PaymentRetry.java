package org.example.supperapp.module.payment.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import org.example.supperapp.module.payment.enums.RetryStatus;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity @Table(name = "payment_retries", indexes = {@Index(name = "idx_retries_payment", columnList = "payment_id")})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class PaymentRetry {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(name = "payment_id", nullable = false) private UUID paymentId;
    @Column(name = "listener_type", length = 50) private String listenerType;
    @Column(name = "payload_json", columnDefinition = "JSON") private String payloadJson;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 15) private RetryStatus status;
    @Column(name = "retry_count") @Builder.Default private Integer retryCount = 0;
    @Column(name = "next_retry_at") private LocalDateTime nextRetryAt;
    @Column(name = "last_error", columnDefinition = "TEXT") private String lastError;
    @Column(name = "created_at") private LocalDateTime createdAt;
    @PrePersist protected void onCreate() { if (createdAt == null) createdAt = LocalDateTime.now(); }
}






