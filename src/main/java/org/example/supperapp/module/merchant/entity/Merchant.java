package org.example.supperapp.module.merchant.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import org.example.supperapp.common.audit.BaseEntity;
import org.example.supperapp.module.merchant.enums.MerchantStatus;
import java.util.UUID;

@Entity
@Table(name = "merchants")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Merchant extends BaseEntity {

    @Column(name = "user_id", nullable = false, unique = true)
    UUID userId;

    @Column(name = "shop_id")
    UUID shopId;

    @Column(name = "business_name", length = 200)
    String businessName;

    @Column(name = "tax_id", length = 50)
    String taxId;

    @Column(name = "bank_name", length = 100)
    String bankName;

    @Column(name = "bank_account", length = 50)
    String bankAccount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    @Builder.Default
    MerchantStatus status = MerchantStatus.PENDING;
}






