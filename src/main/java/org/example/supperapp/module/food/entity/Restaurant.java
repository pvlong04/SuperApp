package org.example.supperapp.module.food.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import org.example.supperapp.module.food.enums.RestaurantStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.UUID;

@Entity
@Table(name = "restaurants", indexes = {
        @Index(name = "idx_restaurants_owner", columnList = "owner_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Restaurant {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    @Column(name = "owner_id", nullable = false)
    UUID ownerId;

    @Column(nullable = false, length = 200)
    String name;

    @Column(columnDefinition = "TEXT")
    String description;

    @Column(length = 500)
    String address;

    @Column(precision = 10, scale = 7)
    BigDecimal latitude;

    @Column(precision = 10, scale = 7)
    BigDecimal longitude;

    @Column(length = 20)
    String phone;

    @Column(name = "logo_url", length = 500)
    String logoUrl;

    @Column(name = "cover_url", length = 500)
    String coverUrl;

    @Column(name = "rating_avg", precision = 2, scale = 1)
    @Builder.Default
    BigDecimal ratingAvg = BigDecimal.ZERO;

    @Column(name = "is_open", nullable = false)
    @Builder.Default
    Boolean isOpen = true;

    @Column(name = "open_time")
    LocalTime openTime;

    @Column(name = "close_time")
    LocalTime closeTime;

    @Column(name = "min_order_amount", precision = 15, scale = 2)
    @Builder.Default
    BigDecimal minOrderAmount = BigDecimal.ZERO;

    @Column(name = "delivery_fee", precision = 15, scale = 2)
    @Builder.Default
    BigDecimal deliveryFee = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    RestaurantStatus status;

    @Column(name = "created_at")
    LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
    }
}






