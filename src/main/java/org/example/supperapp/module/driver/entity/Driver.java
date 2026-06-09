package org.example.supperapp.module.driver.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import org.example.supperapp.module.driver.enums.DriverStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "drivers")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Driver {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    @Column(name = "user_id", nullable = false, unique = true)
    UUID userId;

    @Column(name = "license_number", length = 50)
    String licenseNumber;

    @Column(name = "is_online", nullable = false)
    @Builder.Default
    Boolean isOnline = false;

    @Column(name = "acceptance_rate", precision = 5, scale = 2)
    @Builder.Default
    BigDecimal acceptanceRate = new BigDecimal("100.00");

    @Column(name = "rating_avg", precision = 2, scale = 1)
    @Builder.Default
    BigDecimal ratingAvg = new BigDecimal("5.0");

    @Column(name = "total_trips")
    @Builder.Default
    Integer totalTrips = 0;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    @Builder.Default
    DriverStatus status = DriverStatus.PENDING;

    @Column(name = "created_at")
    LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}






