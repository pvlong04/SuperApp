package org.example.supperapp.module.promotion.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import org.example.supperapp.module.promotion.enums.PromotionType;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity @Table(name = "promotions")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Promotion {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(length = 200) private String name;
    @Enumerated(EnumType.STRING) @Column(length = 15) private PromotionType type;
    @Column(columnDefinition = "TEXT") private String description;
    @Column(name = "start_at") private LocalDateTime startAt;
    @Column(name = "end_at") private LocalDateTime endAt;
    @Column(name = "is_active", nullable = false) @Builder.Default private Boolean isActive = true;
    @Column(name = "created_by") private UUID createdBy;
    @Column(name = "created_at") private LocalDateTime createdAt;
    @PrePersist protected void onCreate() { if (createdAt == null) createdAt = LocalDateTime.now(); }
}







