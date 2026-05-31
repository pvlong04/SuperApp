package org.example.supperapp.module.review.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import java.io.Serializable;
import java.time.LocalDateTime;
@Entity @Table(name = "review_helpful") @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@IdClass(ReviewHelpful.ReviewHelpfulId.class)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ReviewHelpful {
    @Id @Column(name = "user_id") private Long userId;
    @Id @Column(name = "review_id") private Long reviewId;
    @Column(name = "created_at") private LocalDateTime createdAt;
    @PrePersist protected void onCreate() { if (createdAt == null) createdAt = LocalDateTime.now(); }
    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @EqualsAndHashCode
    public static class ReviewHelpfulId implements Serializable { private Long userId; private Long reviewId; }
}





