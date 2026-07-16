package org.example.supperapp.module.food.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "menu_items", indexes = {@Index(name = "idx_menu_items_menu", columnList = "menu_id")})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class MenuItem {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;
    @Column(name = "menu_id", nullable = false)
    UUID menuId;
    @Column(nullable = false, length = 200)
    String name;
    @Column(columnDefinition = "TEXT")
    String description;
    @Column(nullable = false, precision = 15, scale = 2)
    BigDecimal price;
    @Column(name = "image_url", length = 500)
    String imageUrl;
    @Column(name = "is_available", nullable = false)
    @Builder.Default
    Boolean isAvailable = true;
    @Column(name = "sort_order")
    @Builder.Default
    Integer sortOrder = 0;
}






