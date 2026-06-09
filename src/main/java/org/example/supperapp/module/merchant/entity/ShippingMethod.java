package org.example.supperapp.module.merchant.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "shipping_methods", indexes = {
        @Index(name = "idx_shipping_shop", columnList = "shop_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ShippingMethod {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    @Column(name = "shop_id", nullable = false)
    UUID shopId;

    @Column(nullable = false, length = 100)
    String name;

    @Column(name = "base_fee", precision = 15, scale = 2)
    BigDecimal baseFee;

    @Column(name = "free_threshold", precision = 15, scale = 2)
    BigDecimal freeThreshold;

    @Column(name = "estimated_days")
    Integer estimatedDays;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    Boolean isActive = true;
}






