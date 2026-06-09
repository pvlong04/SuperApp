package org.example.supperapp.module.food.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "restaurant_favorites")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@IdClass(RestaurantFavorite.RestaurantFavoriteId.class)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class RestaurantFavorite {
    @Id
    @Column(name = "user_id")
    UUID userId;
    @Id
    @Column(name = "restaurant_id")
    UUID restaurantId;
    @Column(name = "created_at")
    LocalDateTime createdAt;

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
        UUID userId;
        UUID restaurantId;
    }
}






