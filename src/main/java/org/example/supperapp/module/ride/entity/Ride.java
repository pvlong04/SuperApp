package org.example.supperapp.module.ride.entity;

import jakarta.persistence.*;
import lombok.*;
import org.example.supperapp.common.audit.BaseEntity;
import org.example.supperapp.common.enums.VehicleType;
import org.example.supperapp.module.ride.enums.RideStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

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
public class Ride extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "driver_id")
    private Long driverId;

    @Enumerated(EnumType.STRING)
    @Column(name = "vehicle_type", nullable = false, length = 10)
    private VehicleType vehicleType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private RideStatus status;

    @Column(name = "pickup_address", length = 500)
    private String pickupAddress;

    @Column(name = "pickup_lat", precision = 10, scale = 7)
    private BigDecimal pickupLat;

    @Column(name = "pickup_lng", precision = 10, scale = 7)
    private BigDecimal pickupLng;

    @Column(name = "dropoff_address", length = 500)
    private String dropoffAddress;

    @Column(name = "dropoff_lat", precision = 10, scale = 7)
    private BigDecimal dropoffLat;

    @Column(name = "dropoff_lng", precision = 10, scale = 7)
    private BigDecimal dropoffLng;

    @Column(name = "distance_km", precision = 6, scale = 2)
    private BigDecimal distanceKm;

    @Column(name = "estimated_fare", precision = 15, scale = 2)
    private BigDecimal estimatedFare;

    @Column(name = "actual_fare", precision = 15, scale = 2)
    private BigDecimal actualFare;

    @Column(name = "surge_multiplier", precision = 3, scale = 1)
    @Builder.Default
    private BigDecimal surgeMultiplier = BigDecimal.ONE;

    @Column(name = "cancel_reason", length = 500)
    private String cancelReason;

    @Column(name = "started_at")
    private LocalDateTime startedAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @Column(name = "idempotency_key", unique = true, length = 36)
    private String idempotencyKey;
}
