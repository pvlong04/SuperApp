package org.example.supperapp.module.food.entity;

import jakarta.persistence.*;
import lombok.*;
import org.example.supperapp.module.food.enums.DiscountType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "food_promotions", indexes = {@Index(name = "idx_food_promos_restaurant", columnList = "restaurant_id")})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FoodPromotion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "restaurant_id", nullable = false)
    private Long restaurantId;
    @Column(length = 200)
    private String title;
    @Enumerated(EnumType.STRING)
    @Column(name = "discount_type", length = 10)
    private DiscountType discountType;
    @Column(name = "discount_value", precision = 15, scale = 2)
    private BigDecimal discountValue;
    @Column(name = "min_order", precision = 15, scale = 2)
    private BigDecimal minOrder;
    @Column(name = "start_at")
    private LocalDateTime startAt;
    @Column(name = "end_at")
    private LocalDateTime endAt;
    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = true;
}
