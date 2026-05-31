package org.example.supperapp.module.promotion.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity @Table(name = "user_vouchers", uniqueConstraints = {@UniqueConstraint(name = "uk_user_voucher", columnNames = {"user_id", "voucher_id"})})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class UserVoucher {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "user_id", nullable = false) private Long userId;
    @Column(name = "voucher_id", nullable = false) private Long voucherId;
    @Column(name = "claimed_at") private LocalDateTime claimedAt;
    @Column(nullable = false) @Builder.Default private Boolean used = false;
    @Column(name = "used_at") private LocalDateTime usedAt;
}
