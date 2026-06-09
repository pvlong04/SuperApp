package org.example.supperapp.module.food.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import java.util.UUID;
@Entity
@Table(name = "menus", indexes = {@Index(name = "idx_menus_restaurant", columnList = "restaurant_id")})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Menu {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;
    @Column(name = "restaurant_id", nullable = false)
    UUID restaurantId;
    @Column(nullable = false, length = 100)
    String name;
    @Column(name = "sort_order")
    @Builder.Default
    Integer sortOrder = 0;
    @Column(name = "is_active", nullable = false)
    @Builder.Default
    Boolean isActive = true;
}






