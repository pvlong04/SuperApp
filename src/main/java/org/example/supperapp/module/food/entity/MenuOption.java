package org.example.supperapp.module.food.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import java.util.UUID;
@Entity
@Table(name = "menu_options", indexes = {@Index(name = "idx_menu_options_item", columnList = "menu_item_id")})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class MenuOption {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;
    @Column(name = "menu_item_id", nullable = false)
    UUID menuItemId;
    @Column(nullable = false, length = 100)
    String name;
    @Column(nullable = false)
    @Builder.Default
    Boolean required = false;
    @Column(name = "max_select")
    @Builder.Default
    Integer maxSelect = 1;
}






