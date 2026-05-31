package org.example.supperapp.module.driver.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "driver_incentive_progress", uniqueConstraints = {
        @UniqueConstraint(name = "uk_driver_incentive", columnNames = {"driver_id", "incentive_id"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class DriverIncentiveProgress {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(name = "driver_id", nullable = false)
    Long driverId;

    @Column(name = "incentive_id", nullable = false)
    Long incentiveId;

    @Column(name = "current_value", precision = 15, scale = 2)
    @Builder.Default
    BigDecimal currentValue = BigDecimal.ZERO;

    @Column(nullable = false)
    @Builder.Default
    Boolean completed = false;

    @Column(name = "completed_at")
    LocalDateTime completedAt;
}





