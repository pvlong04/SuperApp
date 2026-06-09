package org.example.supperapp.module.payment.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity @Table(name = "webhook_events", uniqueConstraints = {
    @UniqueConstraint(name = "uk_webhook_provider_ext", columnNames = {"provider", "external_id"})
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class WebhookEvent {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(nullable = false, length = 20) private String provider;
    @Column(name = "external_id", nullable = false, length = 100) private String externalId;
    @Column(name = "event_type", length = 50) private String eventType;
    @Column(name = "payload_json", columnDefinition = "JSON") private String payloadJson;
    @Column(nullable = false) @Builder.Default private Boolean processed = false;
    @Column(name = "created_at") private LocalDateTime createdAt;
    @PrePersist protected void onCreate() { if (createdAt == null) createdAt = LocalDateTime.now(); }
}






