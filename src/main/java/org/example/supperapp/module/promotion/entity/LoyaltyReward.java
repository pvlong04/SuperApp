package org.example.supperapp.module.promotion.entity;

import jakarta.persistence.*;
import lombok.*;
import org.example.supperapp.module.promotion.enums.RewardType;

@Entity @Table(name = "loyalty_rewards")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class LoyaltyReward {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(length = 200) private String name;
    @Column(columnDefinition = "TEXT") private String description;
    @Column(name = "points_required", nullable = false) private Integer pointsRequired;
    @Enumerated(EnumType.STRING) @Column(name = "reward_type", length = 10) private RewardType rewardType;
    @Column(name = "reward_value", length = 200) private String rewardValue;
    private Integer stock;
    @Column(name = "is_active", nullable = false) @Builder.Default private Boolean isActive = true;
}
