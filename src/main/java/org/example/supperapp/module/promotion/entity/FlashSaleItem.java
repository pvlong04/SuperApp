package org.example.supperapp.module.promotion.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import java.math.BigDecimal;

@Entity @Table(name = "flash_sale_items")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class FlashSaleItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "flash_sale_id", nullable = false) private Long flashSaleId;
    @Column(name = "sku_id", nullable = false) private Long skuId;
    @Column(name = "flash_price", nullable = false, precision = 15, scale = 2) private BigDecimal flashPrice;
    @Column(nullable = false) private Integer stock;
    @Column(name = "sold_count") @Builder.Default private Integer soldCount = 0;
}





