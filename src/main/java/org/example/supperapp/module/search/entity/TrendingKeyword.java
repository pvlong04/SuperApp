package org.example.supperapp.module.search.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Entity
@Table(name = "trending_keywords")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TrendingKeyword {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 300)
    private String keyword;
    @Column(name = "search_count")
    @Builder.Default
    private Integer searchCount = 0;
    @Column(name = "trending_date")
    private LocalDate trendingDate;
}
