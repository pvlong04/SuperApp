package org.example.supperapp.module.promotion.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity @Table(name = "loyalty_points")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class LoyaltyPoint {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(name = "user_id", nullable = false, unique = true) private UUID userId;
    @Column(nullable = false) @Builder.Default private Integer balance = 0;
    @Column(name = "total_earned") @Builder.Default private Integer totalEarned = 0;
    @Column(name = "total_redeemed") @Builder.Default private Integer totalRedeemed = 0;
    @Column(name = "updated_at") private LocalDateTime updatedAt;
    @PrePersist @PreUpdate protected void onUpdate() { updatedAt = LocalDateTime.now(); }
}






