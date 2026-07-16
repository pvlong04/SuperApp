package org.example.supperapp.module.ai.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import org.example.supperapp.module.ai.enums.FraudDecision;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity @Table(name = "fraud_alerts", indexes = {@Index(name = "idx_fraud_alerts_user", columnList = "user_id")})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class FraudAlert {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(name = "user_id", nullable = false) private UUID userId;
    @Column(name = "ref_type", length = 50) private String refType;
    @Column(name = "ref_id") private UUID refId;
    @Column(name = "risk_score", nullable = false) private Double riskScore;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 10) private FraudDecision decision;
    @Column(columnDefinition = "TEXT") private String reason;
    @Column(nullable = false) @Builder.Default private Boolean reviewed = false;
    @Column(name = "reviewed_by") private UUID reviewedBy;
    @Column(name = "created_at") private LocalDateTime createdAt;
    @PrePersist protected void onCreate() { if (createdAt == null) createdAt = LocalDateTime.now(); }
}







