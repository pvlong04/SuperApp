package org.example.supperapp.module.catalog.entity;

import jakarta.persistence.*;
import lombok.*;

import java.io.Serializable;
import java.time.LocalDateTime;

@Entity
@Table(name = "shop_followers")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@IdClass(ShopFollower.ShopFollowerId.class)
public class ShopFollower {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Id
    @Column(name = "shop_id")
    private Long shopId;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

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
        private Long userId;
        private Long shopId;
    }
}
