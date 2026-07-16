package org.example.supperapp.module.merchant.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import org.example.supperapp.module.merchant.enums.ImportJobStatus;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "bulk_import_jobs", indexes = {
        @Index(name = "idx_import_merchant", columnList = "merchant_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class BulkImportJob {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    @Column(name = "merchant_id", nullable = false)
    UUID merchantId;

    @Column(name = "file_url", nullable = false, length = 500)
    String fileUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    ImportJobStatus status;

    @Column(name = "total_rows")
    Integer totalRows;

    @Column(name = "success_count")
    @Builder.Default
    Integer successCount = 0;

    @Column(name = "error_count")
    @Builder.Default
    Integer errorCount = 0;

    @Column(name = "error_detail_json", columnDefinition = "JSON")
    String errorDetailJson;

    @Column(name = "created_at")
    LocalDateTime createdAt;

    @Column(name = "completed_at")
    LocalDateTime completedAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}






