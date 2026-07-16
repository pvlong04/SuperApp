package org.example.supperapp.module.admin.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "admin_settings")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class AdminSetting {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;
    @Column(name = "setting_key", nullable = false, unique = true, length = 100)
    String settingKey;
    @Column(name = "setting_value", nullable = false, columnDefinition = "TEXT")
    String settingValue;
    @Column(name = "data_type", length = 20)
    String dataType;
    @Column(length = 500)
    String description;
    @Column(name = "updated_by")
    UUID updatedBy;
    @Column(name = "updated_at")
    LocalDateTime updatedAt;

    @PrePersist
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}







