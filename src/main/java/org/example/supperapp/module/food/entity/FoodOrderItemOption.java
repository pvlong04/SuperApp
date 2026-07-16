package org.example.supperapp.module.food.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "food_order_item_options")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class FoodOrderItemOption {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;
    @Column(name = "food_order_item_id", nullable = false)
    UUID foodOrderItemId;
    @Column(name = "option_name", length = 100)
    String optionName;
    @Column(name = "value_name", length = 100)
    String valueName;
    @Column(name = "extra_price", precision = 15, scale = 2)
    BigDecimal extraPrice;
}






