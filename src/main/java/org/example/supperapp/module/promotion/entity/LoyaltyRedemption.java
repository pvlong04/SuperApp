package org.example.supperapp.module.promotion.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import java.time.LocalDateTime;

@Entity @Table(name = "loyalty_redemptions")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class LoyaltyRedemption {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "user_id", nullable = false) private Long userId;
    @Column(name = "reward_id", nullable = false) private Long rewardId;
    @Column(name = "points_spent", nullable = false) private Integer pointsSpent;
    @Column(name = "redeemed_at") private LocalDateTime redeemedAt;
    @PrePersist protected void onCreate() { if (redeemedAt == null) redeemedAt = LocalDateTime.now(); }
}





