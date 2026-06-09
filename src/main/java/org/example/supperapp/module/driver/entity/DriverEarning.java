package org.example.supperapp.module.driver.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "driver_earnings", indexes = {
        @Index(name = "idx_earnings_driver", columnList = "driver_id"),
        @Index(name = "idx_earnings_date", columnList = "earning_date")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class DriverEarning {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    @Column(name = "driver_id", nullable = false)
    UUID driverId;

    @Column(name = "job_id", nullable = false)
    UUID jobId;

    @Column(nullable = false, precision = 15, scale = 2)
    BigDecimal amount;

    @Column(name = "tip_amount", precision = 15, scale = 2)
    @Builder.Default
    BigDecimal tipAmount = BigDecimal.ZERO;

    @Column(name = "incentive_amount", precision = 15, scale = 2)
    @Builder.Default
    BigDecimal incentiveAmount = BigDecimal.ZERO;

    @Column(name = "earning_date", nullable = false)
    LocalDate earningDate;

    @Column(name = "created_at")
    LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}






