package org.example.supperapp.module.ride.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import org.example.supperapp.common.audit.BaseEntity;
import org.example.supperapp.module.ride.enums.ParcelStatus;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "parcels", indexes = {
        @Index(name = "idx_parcels_user", columnList = "user_id"),
        @Index(name = "idx_parcels_driver", columnList = "driver_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Parcel extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    UUID userId;

    @Column(name = "driver_id")
    UUID driverId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    ParcelStatus status;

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

    @Column(name = "receiver_name", length = 100)
    String receiverName;

    @Column(name = "receiver_phone", length = 20)
    String receiverPhone;

    @Column(length = 500)
    String description;

    @Column(name = "weight_kg", precision = 5, scale = 2)
    BigDecimal weightKg;

    @Column(name = "estimated_fee", precision = 15, scale = 2)
    BigDecimal estimatedFee;

    @Column(name = "actual_fee", precision = 15, scale = 2)
    BigDecimal actualFee;

    @Column(name = "idempotency_key", unique = true, length = 36)
    String idempotencyKey;
}






