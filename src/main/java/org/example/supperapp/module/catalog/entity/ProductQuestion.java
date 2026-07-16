package org.example.supperapp.module.catalog.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "product_questions", indexes = {
        @Index(name = "idx_product_questions_product", columnList = "product_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ProductQuestion {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    @Column(name = "product_id", nullable = false)
    UUID productId;

    @Column(name = "user_id", nullable = false)
    UUID userId;

    @Column(nullable = false, columnDefinition = "TEXT")
    String question;

    @Column(columnDefinition = "TEXT")
    String answer;

    @Column(name = "answered_by")
    UUID answeredBy;

    @Column(name = "answered_at")
    LocalDateTime answeredAt;

    @Column(name = "created_at")
    LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}







