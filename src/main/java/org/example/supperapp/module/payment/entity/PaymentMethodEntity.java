package org.example.supperapp.module.payment.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity @Table(name = "payment_methods", indexes = {@Index(name = "idx_payment_methods_user", columnList = "user_id")})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class PaymentMethodEntity {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(name = "user_id", nullable = false) private UUID userId;
    @Column(length = 10) private String type;
    @Column(length = 500) private String token;
    @Column(name = "last_four", length = 4) private String lastFour;
    @Column(length = 20) private String brand;
    @Column(name = "is_default", nullable = false) @Builder.Default private Boolean isDefault = false;
    @Column(name = "created_at") private LocalDateTime createdAt;
    @PrePersist protected void onCreate() { if (createdAt == null) createdAt = LocalDateTime.now(); }
}






