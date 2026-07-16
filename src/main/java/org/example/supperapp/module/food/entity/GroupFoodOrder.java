package org.example.supperapp.module.food.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import org.example.supperapp.module.food.enums.GroupOrderStatus;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "group_food_orders")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class GroupFoodOrder {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;
    @Column(name = "host_user_id", nullable = false)
    UUID hostUserId;
    @Column(name = "restaurant_id", nullable = false)
    UUID restaurantId;
    @Column(name = "join_code", nullable = false, unique = true, length = 10)
    String joinCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    @Builder.Default
    GroupOrderStatus status = GroupOrderStatus.OPEN;

    @Column(name = "food_order_id")
    UUID foodOrderId;
    @Column(name = "expires_at")
    LocalDateTime expiresAt;
    @Column(name = "created_at")
    LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
    }
}






