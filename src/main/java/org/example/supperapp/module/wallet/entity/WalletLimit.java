package org.example.supperapp.module.wallet.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import org.example.supperapp.module.wallet.enums.KycTier;
import java.math.BigDecimal;
import java.util.UUID;

@Entity @Table(name = "wallet_limits")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class WalletLimit {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Enumerated(EnumType.STRING) @Column(name = "kyc_tier", nullable = false, unique = true, length = 10) private KycTier kycTier;
    @Column(name = "daily_topup_limit", precision = 15, scale = 2) private BigDecimal dailyTopupLimit;
    @Column(name = "daily_withdraw_limit", precision = 15, scale = 2) private BigDecimal dailyWithdrawLimit;
    @Column(name = "daily_transfer_limit", precision = 15, scale = 2) private BigDecimal dailyTransferLimit;
    @Column(name = "single_tx_limit", precision = 15, scale = 2) private BigDecimal singleTxLimit;
    @Column(name = "require_2fa_above", precision = 15, scale = 2) private BigDecimal require2faAbove;
}






