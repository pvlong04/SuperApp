package org.example.supperapp.module.catalog.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import org.example.supperapp.common.audit.BaseEntity;
import org.example.supperapp.module.catalog.enums.ShopStatus;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "shops", indexes = {
        @Index(name = "idx_shops_owner", columnList = "owner_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Shop extends BaseEntity {

    @Column(name = "owner_id", nullable = false)
    UUID ownerId;

    @Column(nullable = false, length = 200)
    String name;

    @Column(unique = true, length = 200)
    String slug;

    @Column(columnDefinition = "TEXT")
    String description;

    @Column(name = "logo_url", length = 500)
    String logoUrl;

    @Column(name = "cover_url", length = 500)
    String coverUrl;

    @Column(name = "is_verified", nullable = false)
    @Builder.Default
    Boolean isVerified = false;

    @Column(name = "rating_avg", precision = 2, scale = 1)
    @Builder.Default
    BigDecimal ratingAvg = BigDecimal.ZERO;

    @Column(name = "follower_count")
    @Builder.Default
    Integer followerCount = 0;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    @Builder.Default
    ShopStatus status = ShopStatus.ACTIVE;
}






