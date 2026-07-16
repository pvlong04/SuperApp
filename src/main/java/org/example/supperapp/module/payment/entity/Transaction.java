package org.example.supperapp.module.payment.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import org.example.supperapp.module.payment.enums.TransactionStatus;
import org.example.supperapp.module.payment.enums.TransactionType;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity @Table(name = "transactions", indexes = {@Index(name = "idx_transactions_payment", columnList = "payment_id")})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Transaction {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(name = "payment_id", nullable = false) private UUID paymentId;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 10) private TransactionType type;
    @Column(precision = 15, scale = 2) private BigDecimal amount;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 10) private TransactionStatus status;
    @Column(name = "gateway_response_json", columnDefinition = "JSON") private String gatewayResponseJson;
    @Column(name = "created_at") private LocalDateTime createdAt;
    @PrePersist protected void onCreate() { if (createdAt == null) createdAt = LocalDateTime.now(); }
}






