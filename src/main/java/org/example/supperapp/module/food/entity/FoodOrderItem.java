package org.example.supperapp.module.food.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import java.math.BigDecimal;

@Entity
@Table(name = "food_order_items", indexes = {@Index(name = "idx_food_order_items_order", columnList = "food_order_id")})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class FoodOrderItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @Column(name = "food_order_id", nullable = false)
    Long foodOrderId;
    @Column(name = "menu_item_id", nullable = false)
    Long menuItemId;
    @Column(name = "item_name_snapshot", length = 200)
    String itemNameSnapshot;
    @Column(name = "price_snapshot", precision = 15, scale = 2)
    BigDecimal priceSnapshot;
    @Column(nullable = false)
    Integer quantity;
}





