package org.example.supperapp.module.catalog.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "shop_followers")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@IdClass(ShopFollower.ShopFollowerId.class)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ShopFollower {

    @Id
    @Column(name = "user_id")
    UUID userId;

    @Id
    @Column(name = "shop_id")
    UUID shopId;

    @Column(name = "created_at")
    LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @EqualsAndHashCode
    public static class ShopFollowerId implements Serializable {
        UUID userId;
        UUID shopId;
    }
}






