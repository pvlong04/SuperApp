package org.example.supperapp.module.catalog.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import java.util.UUID;
@Entity
@Table(name = "product_attributes", indexes = {
        @Index(name = "idx_product_attrs_product", columnList = "product_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ProductAttribute {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    @Column(name = "product_id", nullable = false)
    UUID productId;

    @Column(name = "attr_name", nullable = false, length = 100)
    String attrName;

    @Column(name = "attr_value", nullable = false, length = 500)
    String attrValue;
}






