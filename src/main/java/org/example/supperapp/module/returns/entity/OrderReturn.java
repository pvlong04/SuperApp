package org.example.supperapp.module.returns.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import org.example.supperapp.common.audit.BaseEntity;
import org.example.supperapp.module.returns.enums.ReturnStatus;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "order_returns", indexes = {
        @Index(name = "idx_returns_order", columnList = "order_id"),
        @Index(name = "idx_returns_user", columnList = "user_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class OrderReturn extends BaseEntity {

    @Column(name = "order_id", nullable = false)
    UUID orderId;

    @Column(name = "user_id", nullable = false)
    UUID userId;

    @Column(nullable = false, length = 500)
    String reason;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    @Builder.Default
    ReturnStatus status = ReturnStatus.PENDING;

    @Column(name = "refund_amount", precision = 15, scale = 2)
    BigDecimal refundAmount;
}






