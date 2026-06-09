package org.example.supperapp.module.notification.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import java.util.UUID;
@Entity
@Table(name = "notification_preferences")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class NotificationPreference {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;
    @Column(name = "user_id", nullable = false)
    UUID userId;
    @Column(nullable = false, length = 50)
    String category;
    @Column(name = "push_enabled", nullable = false)
    @Builder.Default
    Boolean pushEnabled = true;
    @Column(name = "email_enabled", nullable = false)
    @Builder.Default
    Boolean emailEnabled = true;
}






