package org.example.supperapp.module.ride.entity;

import jakarta.persistence.*;
import lombok.*;
import org.example.supperapp.common.audit.BaseEntity;
import org.example.supperapp.module.ride.enums.ParcelStatus;

import java.math.BigDecimal;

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
public class Parcel extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "driver_id")
    private Long driverId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private ParcelStatus status;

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

    @Column(name = "receiver_name", length = 100)
    private String receiverName;

    @Column(name = "receiver_phone", length = 20)
    private String receiverPhone;

    @Column(length = 500)
    private String description;

    @Column(name = "weight_kg", precision = 5, scale = 2)
    private BigDecimal weightKg;

    @Column(name = "estimated_fee", precision = 15, scale = 2)
    private BigDecimal estimatedFee;

    @Column(name = "actual_fee", precision = 15, scale = 2)
    private BigDecimal actualFee;

    @Column(name = "idempotency_key", unique = true, length = 36)
    private String idempotencyKey;
}
