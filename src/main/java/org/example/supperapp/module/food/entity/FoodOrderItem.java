package org.example.supperapp.module.food.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "food_order_items", indexes = {@Index(name = "idx_food_order_items_order", columnList = "food_order_id")})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FoodOrderItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "food_order_id", nullable = false)
    private Long foodOrderId;
    @Column(name = "menu_item_id", nullable = false)
    private Long menuItemId;
    @Column(name = "item_name_snapshot", length = 200)
    private String itemNameSnapshot;
    @Column(name = "price_snapshot", precision = 15, scale = 2)
    private BigDecimal priceSnapshot;
    @Column(nullable = false)
    private Integer quantity;
}
