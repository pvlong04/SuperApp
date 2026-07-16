package org.example.supperapp.module.ride.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "ride_stops", indexes = {
        @Index(name = "idx_ride_stops_ride", columnList = "ride_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class RideStop {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    @Column(name = "ride_id", nullable = false)
    UUID rideId;

    @Column(name = "stop_order", nullable = false)
    Integer stopOrder;

    @Column(length = 500)
    String address;

    @Column(precision = 10, scale = 7)
    BigDecimal latitude;

    @Column(precision = 10, scale = 7)
    BigDecimal longitude;

    @Column(name = "arrived_at")
    LocalDateTime arrivedAt;
}






