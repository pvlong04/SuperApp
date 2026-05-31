package org.example.supperapp.module.returns.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "order_return_items", indexes = {
        @Index(name = "idx_return_items_return", columnList = "return_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderReturnItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "return_id", nullable = false)
    private Long returnId;

    @Column(name = "order_item_id", nullable = false)
    private Long orderItemId;

    @Column(nullable = false)
    private Integer quantity;
}
