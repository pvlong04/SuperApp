package org.example.supperapp.module.search.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "trending_keywords")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class TrendingKeyword {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;
    @Column(nullable = false, length = 300)
    String keyword;
    @Column(name = "search_count")
    @Builder.Default
    Integer searchCount = 0;
    @Column(name = "trending_date")
    LocalDate trendingDate;
}






