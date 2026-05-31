package org.example.supperapp.module.review.entity;
import jakarta.persistence.*;
import lombok.*;
@Entity @Table(name = "review_images") @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ReviewImage {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "review_id", nullable = false) private Long reviewId;
    @Column(name = "image_url", nullable = false, length = 500) private String imageUrl;
    @Column(name = "sort_order") @Builder.Default private Integer sortOrder = 0;
}
