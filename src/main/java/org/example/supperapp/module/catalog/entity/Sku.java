package org.example.supperapp.module.catalog.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import org.example.supperapp.common.audit.BaseEntity;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "skus", indexes = {
        @Index(name = "idx_skus_product", columnList = "product_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Sku extends BaseEntity {

    @Column(name = "product_id", nullable = false)
    UUID productId;

    @Column(name = "sku_code", unique = true, length = 50)
    String skuCode;

    @Column(length = 200)
    String name;

    @Column(nullable = false, precision = 15, scale = 2)
    BigDecimal price;

    @Column(nullable = false)
    @Builder.Default
    Integer stock = 0;

    @Version
    @Column(nullable = false)
    @Builder.Default
    Integer version = 0;

    @Column(name = "attributes_json", columnDefinition = "JSON")
    String attributesJson;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    Boolean isActive = true;
}






