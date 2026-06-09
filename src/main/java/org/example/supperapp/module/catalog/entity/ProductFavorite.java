package org.example.supperapp.module.catalog.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "product_favorites")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@IdClass(ProductFavorite.ProductFavoriteId.class)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ProductFavorite {

    @Id
    @Column(name = "user_id")
    UUID userId;

    @Id
    @Column(name = "product_id")
    UUID productId;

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
    public static class ProductFavoriteId implements Serializable {
        UUID userId;
        UUID productId;
    }
}






