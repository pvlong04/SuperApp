package org.example.supperapp.module.review.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;

import java.util.UUID;

@Entity
@Table(name = "review_images")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ReviewImage {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(name = "review_id", nullable = false)
    private UUID reviewId;
    @Column(name = "image_url", nullable = false, length = 500)
    private String imageUrl;
    @Column(name = "sort_order")
    @Builder.Default
    private Integer sortOrder = 0;
}






