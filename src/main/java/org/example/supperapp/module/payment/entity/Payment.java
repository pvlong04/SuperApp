package org.example.supperapp.module.payment.entity;

import jakarta.persistence.*;
import lombok.*;
import org.example.supperapp.common.audit.BaseEntity;
import org.example.supperapp.common.enums.PaymentMethod;
import org.example.supperapp.module.payment.enums.PaymentRefType;
import org.example.supperapp.module.payment.enums.PaymentStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity @Table(name = "payments", indexes = {
    @Index(name = "idx_payments_user", columnList = "user_id"),
    @Index(name = "idx_payments_ref", columnList = "ref_type, ref_id"),
    @Index(name = "idx_payments_status", columnList = "status")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Payment extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private Long userId;

    /** Polymorphic reference type: ORDER, RIDE, FOOD, WALLET */
    @Enumerated(EnumType.STRING)
    @Column(name = "ref_type", nullable = false, length = 15)
    private PaymentRefType refType;

    /** Polymorphic reference ID — points to orders/rides/food_orders based on ref_type */
    @Column(name = "ref_id", nullable = false)
    private Long refId;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", length = 10)
    private PaymentMethod paymentMethod;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    @Builder.Default
    private PaymentStatus status = PaymentStatus.PENDING;

    @Column(name = "gateway_tx_id", length = 100)
    private String gatewayTxId;

    @Column(name = "payment_url", length = 1000)
    private String paymentUrl;

    @Column(name = "paid_at")
    private LocalDateTime paidAt;
}
