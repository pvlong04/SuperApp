package org.example.supperapp.module.food.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "food_order_item_options")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FoodOrderItemOption {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "food_order_item_id", nullable = false)
    private Long foodOrderItemId;
    @Column(name = "option_name", length = 100)
    private String optionName;
    @Column(name = "value_name", length = 100)
    private String valueName;
    @Column(name = "extra_price", precision = 15, scale = 2)
    private BigDecimal extraPrice;
}
