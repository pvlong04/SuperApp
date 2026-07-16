package org.example.supperapp.module.wallet.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import org.example.supperapp.common.audit.BaseEntity;
import org.example.supperapp.module.wallet.enums.KycTier;
import java.math.BigDecimal;
import java.util.UUID;

@Entity @Table(name = "wallets")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Wallet extends BaseEntity {
    @Column(name = "user_id", nullable = false, unique = true) private UUID userId;
    @Column(nullable = false, precision = 15, scale = 2) @Builder.Default private BigDecimal balance = BigDecimal.ZERO;
    @Column(length = 3) @Builder.Default private String currency = "VND";

    @Version
    @Column(nullable = false)
    @Builder.Default
    Integer version = 0;

    @Column(name = "totp_secret_encrypted", length = 512) private String totpSecretEncrypted;
    @Column(name = "totp_enabled", nullable = false) @Builder.Default private Boolean totpEnabled = false;
    @Enumerated(EnumType.STRING) @Column(name = "kyc_tier", length = 10) @Builder.Default private KycTier kycTier = KycTier.BASIC;
}






