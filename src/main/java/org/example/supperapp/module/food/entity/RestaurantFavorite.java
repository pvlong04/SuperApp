package org.example.supperapp.module.food.entity;

import jakarta.persistence.*;
import lombok.*;

import java.io.Serializable;
import java.time.LocalDateTime;

@Entity
@Table(name = "restaurant_favorites")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@IdClass(RestaurantFavorite.RestaurantFavoriteId.class)
public class RestaurantFavorite {
    @Id
    @Column(name = "user_id")
    private Long userId;
    @Id
    @Column(name = "restaurant_id")
    private Long restaurantId;
    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @EqualsAndHashCode
    public static class RestaurantFavoriteId implements Serializable {
        private Long userId;
        private Long restaurantId;
    }
}
