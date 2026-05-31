package org.example.supperapp.module.driver.entity;

import jakarta.persistence.*;
import lombok.*;
import org.example.supperapp.module.driver.enums.IncentiveType;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "driver_incentives")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DriverIncentive {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(length = 15)
    private IncentiveType type;

    @Column(name = "target_value", precision = 15, scale = 2)
    private BigDecimal targetValue;

    @Column(name = "reward_amount", precision = 15, scale = 2)
    private BigDecimal rewardAmount;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = true;
}
