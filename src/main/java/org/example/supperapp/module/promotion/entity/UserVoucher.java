package org.example.supperapp.module.promotion.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity @Table(name = "user_vouchers", uniqueConstraints = {@UniqueConstraint(name = "uk_user_voucher", columnNames = {"user_id", "voucher_id"})})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class UserVoucher {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(name = "user_id", nullable = false) private UUID userId;
    @Column(name = "voucher_id", nullable = false) private UUID voucherId;
    @Column(name = "claimed_at") private LocalDateTime claimedAt;
    @Column(nullable = false) @Builder.Default private Boolean used = false;
    @Column(name = "used_at") private LocalDateTime usedAt;
}






