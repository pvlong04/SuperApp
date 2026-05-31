package org.example.supperapp.module.food.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "menus", indexes = {@Index(name = "idx_menus_restaurant", columnList = "restaurant_id")})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Menu {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "restaurant_id", nullable = false)
    private Long restaurantId;
    @Column(nullable = false, length = 100)
    private String name;
    @Column(name = "sort_order")
    @Builder.Default
    private Integer sortOrder = 0;
    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = true;
}
