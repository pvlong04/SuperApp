package org.example.supperapp.module.merchant.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "shipping_methods", indexes = {
        @Index(name = "idx_shipping_shop", columnList = "shop_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ShippingMethod {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "shop_id", nullable = false)
    private Long shopId;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "base_fee", precision = 15, scale = 2)
    private BigDecimal baseFee;

    @Column(name = "free_threshold", precision = 15, scale = 2)
    private BigDecimal freeThreshold;

    @Column(name = "estimated_days")
    private Integer estimatedDays;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = true;
}
