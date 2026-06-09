package org.example.supperapp.module.order.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "invoices")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Invoice {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    @Column(name = "order_id", nullable = false, unique = true)
    UUID orderId;

    @Column(name = "invoice_number", nullable = false, unique = true, length = 30)
    String invoiceNumber;

    @Column(name = "file_url", length = 500)
    String fileUrl;

    @Column(name = "generated_at")
    LocalDateTime generatedAt;
}






