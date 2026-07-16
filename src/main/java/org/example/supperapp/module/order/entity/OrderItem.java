package org.example.supperapp.module.order.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "order_items", indexes = {
        @Index(name = "idx_order_items_order", columnList = "order_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    @Column(name = "order_id", nullable = false)
    UUID orderId;

    @Column(name = "sku_id", nullable = false)
    UUID skuId;

    @Column(name = "product_name_snapshot", nullable = false, length = 300)
    String productNameSnapshot;

    @Column(name = "sku_name_snapshot", length = 200)
    String skuNameSnapshot;

    @Column(name = "price_snapshot", nullable = false, precision = 15, scale = 2)
    BigDecimal priceSnapshot;

    @Column(nullable = false)
    Integer quantity;

    @Column(name = "image_url_snapshot", length = 500)
    String imageUrlSnapshot;
}






