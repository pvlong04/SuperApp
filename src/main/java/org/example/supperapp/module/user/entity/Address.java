package org.example.supperapp.module.user.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import org.example.supperapp.common.audit.BaseEntity;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "addresses", indexes = {
        @Index(name = "idx_addresses_user", columnList = "user_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Address extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    UUID userId;

    @Column(length = 50)
    String label;

    @Column(name = "full_address", nullable = false, length = 500)
    String fullAddress;

    @Column(precision = 10, scale = 7)
    BigDecimal latitude;

    @Column(precision = 10, scale = 7)
    BigDecimal longitude;

    @Column(name = "is_default", nullable = false)
    @Builder.Default
    Boolean isDefault = false;
}






