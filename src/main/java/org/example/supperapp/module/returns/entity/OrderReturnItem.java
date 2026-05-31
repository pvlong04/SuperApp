package org.example.supperapp.module.returns.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
@Entity
@Table(name = "order_return_items", indexes = {
        @Index(name = "idx_return_items_return", columnList = "return_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class OrderReturnItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(name = "return_id", nullable = false)
    Long returnId;

    @Column(name = "order_item_id", nullable = false)
    Long orderItemId;

    @Column(nullable = false)
    Integer quantity;
}





