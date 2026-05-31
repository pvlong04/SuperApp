package org.example.supperapp.module.food.entity;

import jakarta.persistence.*;
import lombok.*;
import org.example.supperapp.common.audit.BaseEntity;
import org.example.supperapp.module.food.enums.FoodOrderStatus;

import java.math.BigDecimal;

@Entity
@Table(name = "food_orders", indexes = {
        @Index(name = "idx_food_orders_user", columnList = "user_id"),
        @Index(name = "idx_food_orders_restaurant", columnList = "restaurant_id"),
        @Index(name = "idx_food_orders_status", columnList = "status")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FoodOrder extends BaseEntity {
    @Column(name = "user_id", nullable = false)
    private Long userId;
    @Column(name = "restaurant_id", nullable = false)
    private Long restaurantId;
    @Column(name = "driver_id")
    private Long driverId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private FoodOrderStatus status;

    @Column(precision = 15, scale = 2)
    private BigDecimal subtotal;
    @Column(name = "delivery_fee", precision = 15, scale = 2)
    private BigDecimal deliveryFee;
    @Column(name = "discount_amount", precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal discountAmount = BigDecimal.ZERO;
    @Column(name = "total_amount", precision = 15, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "delivery_address", length = 500)
    private String deliveryAddress;
    @Column(name = "delivery_lat", precision = 10, scale = 7)
    private BigDecimal deliveryLat;
    @Column(name = "delivery_lng", precision = 10, scale = 7)
    private BigDecimal deliveryLng;
    @Column(columnDefinition = "TEXT")
    private String note;
    @Column(name = "cancel_reason", length = 500)
    private String cancelReason;
    @Column(name = "idempotency_key", unique = true, length = 36)
    private String idempotencyKey;
}
