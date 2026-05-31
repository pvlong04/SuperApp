package org.example.supperapp.module.merchant.entity;

import jakarta.persistence.*;
import lombok.*;
import org.example.supperapp.module.merchant.enums.ImportJobStatus;

import java.time.LocalDateTime;

@Entity
@Table(name = "bulk_import_jobs", indexes = {
        @Index(name = "idx_import_merchant", columnList = "merchant_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BulkImportJob {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "merchant_id", nullable = false)
    private Long merchantId;

    @Column(name = "file_url", nullable = false, length = 500)
    private String fileUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private ImportJobStatus status;

    @Column(name = "total_rows")
    private Integer totalRows;

    @Column(name = "success_count")
    @Builder.Default
    private Integer successCount = 0;

    @Column(name = "error_count")
    @Builder.Default
    private Integer errorCount = 0;

    @Column(name = "error_detail_json", columnDefinition = "JSON")
    private String errorDetailJson;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
