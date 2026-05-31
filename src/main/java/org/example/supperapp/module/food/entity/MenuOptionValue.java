package org.example.supperapp.module.food.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import java.math.BigDecimal;

@Entity
@Table(name = "menu_option_values", indexes = {@Index(name = "idx_option_values_option", columnList = "option_id")})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class MenuOptionValue {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @Column(name = "option_id", nullable = false)
    Long optionId;
    @Column(nullable = false, length = 100)
    String value;
    @Column(name = "extra_price", precision = 15, scale = 2)
    @Builder.Default
    BigDecimal extraPrice = BigDecimal.ZERO;
}





