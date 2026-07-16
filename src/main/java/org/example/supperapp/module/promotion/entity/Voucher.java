package org.example.supperapp.module.promotion.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import org.example.supperapp.common.audit.BaseEntity;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity @Table(name = "vouchers")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Voucher extends BaseEntity {
    @Column(nullable = false, unique = true, length = 50) private String code;
    @Column(name = "discount_type", length = 10) private String discountType;
    @Column(name = "discount_value", precision = 15, scale = 2) private BigDecimal discountValue;
    @Column(name = "max_discount", precision = 15, scale = 2) private BigDecimal maxDiscount;
    @Column(name = "min_order_amount", precision = 15, scale = 2) @Builder.Default private BigDecimal minOrderAmount = BigDecimal.ZERO;
    @Column private Integer quota;
    @Column(name = "used_count") @Builder.Default private Integer usedCount = 0;
    @Column(name = "single_use_global", nullable = false) @Builder.Default private Boolean singleUseGlobal = false;
    @Column(name = "start_at") private LocalDateTime startAt;
    @Column(name = "end_at") private LocalDateTime endAt;
    @Column(name = "is_active", nullable = false) @Builder.Default private Boolean isActive = true;
}





