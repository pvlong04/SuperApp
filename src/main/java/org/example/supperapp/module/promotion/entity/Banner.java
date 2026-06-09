package org.example.supperapp.module.promotion.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import org.example.supperapp.module.promotion.enums.BannerPlacement;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity @Table(name = "banners")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Banner {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(length = 200) private String title;
    @Column(name = "image_url", nullable = false, length = 500) private String imageUrl;
    @Column(name = "link_url", length = 500) private String linkUrl;
    @Enumerated(EnumType.STRING) @Column(length = 10) private BannerPlacement placement;
    @Column(name = "sort_order") @Builder.Default private Integer sortOrder = 0;
    @Column(name = "start_at") private LocalDateTime startAt;
    @Column(name = "end_at") private LocalDateTime endAt;
    @Column(name = "is_active", nullable = false) @Builder.Default private Boolean isActive = true;
    @Column(name = "created_at") private LocalDateTime createdAt;
    @PrePersist protected void onCreate() { if (createdAt == null) createdAt = LocalDateTime.now(); }
}






