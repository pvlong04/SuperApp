package org.example.supperapp.module.driver.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import org.example.supperapp.common.audit.BaseEntity;
import org.example.supperapp.module.driver.enums.DriverJobStatus;
import org.example.supperapp.module.driver.enums.DriverJobType;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "driver_jobs", indexes = {
        @Index(name = "idx_driver_jobs_driver", columnList = "driver_id"),
        @Index(name = "idx_driver_jobs_type_ref", columnList = "type, ref_id"),
        @Index(name = "idx_driver_jobs_status", columnList = "status")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class DriverJob extends BaseEntity {

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    DriverJobType type;

    /** Polymorphic reference — NO DB-level FK. Points to rides/food_orders/parcels based on type. */
    @Column(name = "ref_id", nullable = false)
    UUID refId;

    @Column(name = "driver_id")
    UUID driverId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    DriverJobStatus status;

    @Column(name = "pickup_lat", precision = 10, scale = 7)
    BigDecimal pickupLat;

    @Column(name = "pickup_lng", precision = 10, scale = 7)
    BigDecimal pickupLng;

    @Column(name = "dropoff_lat", precision = 10, scale = 7)
    BigDecimal dropoffLat;

    @Column(name = "dropoff_lng", precision = 10, scale = 7)
    BigDecimal dropoffLng;

    @Column(name = "offer_expires_at")
    LocalDateTime offerExpiresAt;

    @Column(name = "accepted_at")
    LocalDateTime acceptedAt;

    @Column(name = "completed_at")
    LocalDateTime completedAt;
}






