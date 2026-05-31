package org.example.supperapp.module.ride.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Partitioned by RANGE on recorded_at — see Flyway migration. */
@Entity
@Table(name = "ride_locations", indexes = {
        @Index(name = "idx_ride_loc_ride", columnList = "ride_id"),
        @Index(name = "idx_ride_loc_time", columnList = "recorded_at")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class RideLocation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(name = "ride_id", nullable = false)
    Long rideId;

    @Column(nullable = false, precision = 10, scale = 7)
    BigDecimal latitude;

    @Column(nullable = false, precision = 10, scale = 7)
    BigDecimal longitude;

    @Column(name = "recorded_at", nullable = false)
    LocalDateTime recordedAt;
}





