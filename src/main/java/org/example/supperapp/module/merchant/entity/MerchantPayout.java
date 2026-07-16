package org.example.supperapp.module.merchant.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import org.example.supperapp.module.merchant.enums.PayoutStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "merchant_payouts", indexes = {
        @Index(name = "idx_payouts_merchant", columnList = "merchant_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class MerchantPayout {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    @Column(name = "merchant_id", nullable = false)
    UUID merchantId;

    @Column(nullable = false, precision = 15, scale = 2)
    BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    PayoutStatus status;

    @Column(name = "bank_reference", length = 100)
    String bankReference;

    @Column(name = "requested_at")
    LocalDateTime requestedAt;

    @Column(name = "completed_at")
    LocalDateTime completedAt;
}






