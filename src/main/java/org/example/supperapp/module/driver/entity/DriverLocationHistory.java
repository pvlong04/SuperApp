package org.example.supperapp.module.driver.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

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
@FieldDefaults(level = AccessLevel.PRIVATE)
public class DriverLocationHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    @Column(name = "driver_id", nullable = false)
    UUID driverId;

    @Column(nullable = false, precision = 10, scale = 7)
    BigDecimal latitude;

    @Column(nullable = false, precision = 10, scale = 7)
    BigDecimal longitude;

    @Column(precision = 5, scale = 1)
    BigDecimal speed;

    @Column(precision = 5, scale = 1)
    BigDecimal heading;

    @Column(name = "recorded_at", nullable = false)
    LocalDateTime recordedAt;
}






