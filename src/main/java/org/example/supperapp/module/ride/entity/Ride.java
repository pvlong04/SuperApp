package org.example.supperapp.module.ride.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import org.example.supperapp.common.audit.BaseEntity;
import org.example.supperapp.common.enums.VehicleType;
import org.example.supperapp.module.ride.enums.RideStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "rides", indexes = {
        @Index(name = "idx_rides_user", columnList = "user_id"),
        @Index(name = "idx_rides_driver", columnList = "driver_id"),
        @Index(name = "idx_rides_status", columnList = "status")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Ride extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    UUID userId;

    @Column(name = "driver_id")
    UUID driverId;

    @Enumerated(EnumType.STRING)
    @Column(name = "vehicle_type", nullable = false, length = 10)
    VehicleType vehicleType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    RideStatus status;

    @Column(name = "pickup_address", length = 500)
    String pickupAddress;

    @Column(name = "pickup_lat", precision = 10, scale = 7)
    BigDecimal pickupLat;

    @Column(name = "pickup_lng", precision = 10, scale = 7)
    BigDecimal pickupLng;

    @Column(name = "dropoff_address", length = 500)
    String dropoffAddress;

    @Column(name = "dropoff_lat", precision = 10, scale = 7)
    BigDecimal dropoffLat;

    @Column(name = "dropoff_lng", precision = 10, scale = 7)
    BigDecimal dropoffLng;

    @Column(name = "distance_km", precision = 6, scale = 2)
    BigDecimal distanceKm;

    @Column(name = "estimated_fare", precision = 15, scale = 2)
    BigDecimal estimatedFare;

    @Column(name = "actual_fare", precision = 15, scale = 2)
    BigDecimal actualFare;

    @Column(name = "surge_multiplier", precision = 3, scale = 1)
    @Builder.Default
    BigDecimal surgeMultiplier = BigDecimal.ONE;

    @Column(name = "cancel_reason", length = 500)
    String cancelReason;

    @Column(name = "started_at")
    LocalDateTime startedAt;

    @Column(name = "completed_at")
    LocalDateTime completedAt;

    @Column(name = "idempotency_key", unique = true, length = 36)
    String idempotencyKey;
}






