package org.example.supperapp.module.catalog.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import org.example.supperapp.common.audit.BaseEntity;
import org.example.supperapp.module.catalog.enums.ProductStatus;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "products", indexes = {
        @Index(name = "idx_products_shop", columnList = "shop_id"),
        @Index(name = "idx_products_category", columnList = "category_id"),
        @Index(name = "idx_products_status", columnList = "status")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Product extends BaseEntity {

    @Column(name = "shop_id", nullable = false)
    UUID shopId;

    @Column(name = "category_id")
    UUID categoryId;

    @Column(nullable = false, length = 300)
    String name;

    @Column(unique = true, length = 300)
    String slug;

    @Column(columnDefinition = "TEXT")
    String description;

    @Column(name = "min_price", precision = 15, scale = 2)
    BigDecimal minPrice;

    @Column(name = "max_price", precision = 15, scale = 2)
    BigDecimal maxPrice;

    @Column(name = "rating_avg", precision = 2, scale = 1)
    @Builder.Default
    BigDecimal ratingAvg = BigDecimal.ZERO;

    @Column(name = "review_count")
    @Builder.Default
    Integer reviewCount = 0;

    @Column(name = "sold_count")
    @Builder.Default
    Integer soldCount = 0;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    @Builder.Default
    ProductStatus status = ProductStatus.DRAFT;
}






