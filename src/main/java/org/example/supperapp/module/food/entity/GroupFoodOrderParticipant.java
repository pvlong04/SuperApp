package org.example.supperapp.module.food.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import java.time.LocalDateTime;

@Entity
@Table(name = "group_food_order_participants", uniqueConstraints = {
        @UniqueConstraint(name = "uk_group_participant", columnNames = {"group_order_id", "user_id"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class GroupFoodOrderParticipant {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @Column(name = "group_order_id", nullable = false)
    Long groupOrderId;
    @Column(name = "user_id", nullable = false)
    Long userId;
    @Column(name = "items_json", columnDefinition = "JSON")
    String itemsJson;
    @Column(name = "joined_at")
    LocalDateTime joinedAt;

    @PrePersist
    protected void onCreate() {
        if (joinedAt == null) joinedAt = LocalDateTime.now();
    }
}





