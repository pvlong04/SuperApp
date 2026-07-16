package org.example.supperapp.module.payment.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import org.example.supperapp.module.payment.enums.RefundStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity @Table(name = "refunds", indexes = {@Index(name = "idx_refunds_payment", columnList = "payment_id"), @Index(name = "idx_refunds_user", columnList = "user_id")})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Refund {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(name = "payment_id", nullable = false) private UUID paymentId;
    @Column(name = "user_id", nullable = false) private UUID userId;
    @Column(precision = 15, scale = 2) private BigDecimal amount;
    @Column(length = 500) private String reason;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 10) private RefundStatus status;
    @Column(name = "reviewed_by") private UUID reviewedBy;
    @Column(name = "reviewed_at") private LocalDateTime reviewedAt;
    @Column(name = "created_at") private LocalDateTime createdAt;
    @PrePersist protected void onCreate() { if (createdAt == null) createdAt = LocalDateTime.now(); }
}







