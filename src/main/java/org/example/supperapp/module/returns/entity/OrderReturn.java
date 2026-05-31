package org.example.supperapp.module.returns.entity;

import jakarta.persistence.*;
import lombok.*;
import org.example.supperapp.common.audit.BaseEntity;
import org.example.supperapp.module.returns.enums.ReturnStatus;

import java.math.BigDecimal;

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
public class OrderReturn extends BaseEntity {

    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false, length = 500)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    @Builder.Default
    private ReturnStatus status = ReturnStatus.PENDING;

    @Column(name = "refund_amount", precision = 15, scale = 2)
    private BigDecimal refundAmount;
}
