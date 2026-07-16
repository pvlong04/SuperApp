package org.example.supperapp.module.food.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import org.example.supperapp.common.audit.BaseEntity;
import org.example.supperapp.module.food.enums.FoodOrderStatus;

import java.math.BigDecimal;
import java.util.UUID;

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
@FieldDefaults(level = AccessLevel.PRIVATE)
public class FoodOrder extends BaseEntity {
    @Column(name = "user_id", nullable = false)
    UUID userId;
    @Column(name = "restaurant_id", nullable = false)
    UUID restaurantId;
    @Column(name = "driver_id")
    UUID driverId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    FoodOrderStatus status;

    @Column(precision = 15, scale = 2)
    BigDecimal subtotal;
    @Column(name = "delivery_fee", precision = 15, scale = 2)
    BigDecimal deliveryFee;
    @Column(name = "discount_amount", precision = 15, scale = 2)
    @Builder.Default
    BigDecimal discountAmount = BigDecimal.ZERO;
    @Column(name = "total_amount", precision = 15, scale = 2)
    BigDecimal totalAmount;

    @Column(name = "delivery_address", length = 500)
    String deliveryAddress;
    @Column(name = "delivery_lat", precision = 10, scale = 7)
    BigDecimal deliveryLat;
    @Column(name = "delivery_lng", precision = 10, scale = 7)
    BigDecimal deliveryLng;
    @Column(columnDefinition = "TEXT")
    String note;
    @Column(name = "cancel_reason", length = 500)
    String cancelReason;
    @Column(name = "idempotency_key", unique = true, length = 36)
    String idempotencyKey;
}






