package org.example.supperapp.module.food.entity;

import jakarta.persistence.*;
import lombok.*;
import org.example.supperapp.module.food.enums.GroupOrderStatus;

import java.time.LocalDateTime;

@Entity
@Table(name = "group_food_orders")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GroupFoodOrder {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "host_user_id", nullable = false)
    private Long hostUserId;
    @Column(name = "restaurant_id", nullable = false)
    private Long restaurantId;
    @Column(name = "join_code", nullable = false, unique = true, length = 10)
    private String joinCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    @Builder.Default
    private GroupOrderStatus status = GroupOrderStatus.OPEN;

    @Column(name = "food_order_id")
    private Long foodOrderId;
    @Column(name = "expires_at")
    private LocalDateTime expiresAt;
    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
    }
}
