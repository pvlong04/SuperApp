package org.example.supperapp.module.admin.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "admin_settings")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminSetting {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "setting_key", nullable = false, unique = true, length = 100)
    private String settingKey;
    @Column(name = "setting_value", nullable = false, columnDefinition = "TEXT")
    private String settingValue;
    @Column(name = "data_type", length = 20)
    private String dataType;
    @Column(length = 500)
    private String description;
    @Column(name = "updated_by")
    private Long updatedBy;
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
