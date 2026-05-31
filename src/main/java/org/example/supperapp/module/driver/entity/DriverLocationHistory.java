package org.example.supperapp.module.driver.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Partitioned by RANGE on recorded_at — partition setup in Flyway migration. */
@Entity
@Table(name = "driver_location_history", indexes = {
        @Index(name = "idx_driver_loc_driver", columnList = "driver_id"),
        @Index(name = "idx_driver_loc_time", columnList = "recorded_at")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DriverLocationHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "driver_id", nullable = false)
    private Long driverId;

    @Column(nullable = false, precision = 10, scale = 7)
    private BigDecimal latitude;

    @Column(nullable = false, precision = 10, scale = 7)
    private BigDecimal longitude;

    @Column(precision = 5, scale = 1)
    private BigDecimal speed;

    @Column(precision = 5, scale = 1)
    private BigDecimal heading;

    @Column(name = "recorded_at", nullable = false)
    private LocalDateTime recordedAt;
}
