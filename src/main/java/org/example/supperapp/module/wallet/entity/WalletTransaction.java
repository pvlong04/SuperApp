package org.example.supperapp.module.wallet.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import org.example.supperapp.module.wallet.enums.WalletTransactionType;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity @Table(name = "wallet_transactions", indexes = {
    @Index(name = "idx_wallet_tx_wallet", columnList = "wallet_id"),
    @Index(name = "idx_wallet_tx_created", columnList = "created_at")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class WalletTransaction {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(name = "wallet_id", nullable = false) private UUID walletId;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 15) private WalletTransactionType type;
    @Column(nullable = false, precision = 15, scale = 2) private BigDecimal amount;
    @Column(name = "balance_after", precision = 15, scale = 2) private BigDecimal balanceAfter;
    @Column(name = "ref_type", length = 50) private String refType;
    @Column(name = "ref_id") private UUID refId;
    @Column(name = "counterparty_wallet_id") private UUID counterpartyWalletId;
    @Column(length = 500) private String description;
    @Column(name = "idempotency_key", unique = true, length = 36) private String idempotencyKey;
    @Column(name = "created_at") private LocalDateTime createdAt;
    @PrePersist protected void onCreate() { if (createdAt == null) createdAt = LocalDateTime.now(); }
}






