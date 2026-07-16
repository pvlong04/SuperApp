package org.example.supperapp.module.promotion.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import org.example.supperapp.module.promotion.enums.RewardType;
import java.util.UUID;

@Entity @Table(name = "loyalty_rewards")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class LoyaltyReward {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(length = 200) private String name;
    @Column(columnDefinition = "TEXT") private String description;
    @Column(name = "points_required", nullable = false) private Integer pointsRequired;
    @Enumerated(EnumType.STRING) @Column(name = "reward_type", length = 10) private RewardType rewardType;
    @Column(name = "reward_value", length = 200) private String rewardValue;
    Integer stock;
    @Column(name = "is_active", nullable = false) @Builder.Default private Boolean isActive = true;
}






