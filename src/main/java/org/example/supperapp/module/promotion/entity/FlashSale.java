package org.example.supperapp.module.promotion.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import org.example.supperapp.module.promotion.enums.FlashSaleStatus;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity @Table(name = "flash_sales")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class FlashSale {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(name = "promotion_id") private UUID promotionId;
    @Column(length = 200) private String name;
    @Column(name = "start_at", nullable = false) private LocalDateTime startAt;
    @Column(name = "end_at", nullable = false) private LocalDateTime endAt;
    @Enumerated(EnumType.STRING) @Column(length = 10) private FlashSaleStatus status;
}






