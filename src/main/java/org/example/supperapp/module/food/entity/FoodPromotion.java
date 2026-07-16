package org.example.supperapp.module.food.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import org.example.supperapp.module.food.enums.DiscountType;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "food_promotions", indexes = {@Index(name = "idx_food_promos_restaurant", columnList = "restaurant_id")})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class FoodPromotion {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;
    @Column(name = "restaurant_id", nullable = false)
    UUID restaurantId;
    @Column(length = 200)
    String title;
    @Enumerated(EnumType.STRING)
    @Column(name = "discount_type", length = 10)
    DiscountType discountType;
    @Column(name = "discount_value", precision = 15, scale = 2)
    BigDecimal discountValue;
    @Column(name = "min_order", precision = 15, scale = 2)
    BigDecimal minOrder;
    @Column(name = "start_at")
    LocalDateTime startAt;
    @Column(name = "end_at")
    LocalDateTime endAt;
    @Column(name = "is_active", nullable = false)
    @Builder.Default
    Boolean isActive = true;
}






