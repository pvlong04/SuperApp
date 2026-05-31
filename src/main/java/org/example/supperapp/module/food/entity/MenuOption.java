package org.example.supperapp.module.food.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "menu_options", indexes = {@Index(name = "idx_menu_options_item", columnList = "menu_item_id")})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MenuOption {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "menu_item_id", nullable = false)
    private Long menuItemId;
    @Column(nullable = false, length = 100)
    private String name;
    @Column(nullable = false)
    @Builder.Default
    private Boolean required = false;
    @Column(name = "max_select")
    @Builder.Default
    private Integer maxSelect = 1;
}
