package org.example.supperapp.module.catalog.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "product_attributes", indexes = {
        @Index(name = "idx_product_attrs_product", columnList = "product_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductAttribute {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "attr_name", nullable = false, length = 100)
    private String attrName;

    @Column(name = "attr_value", nullable = false, length = 500)
    private String attrValue;
}
