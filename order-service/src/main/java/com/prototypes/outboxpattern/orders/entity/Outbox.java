package com.prototypes.outboxpattern.orders.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "outbox")
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Data
@Builder
public class Outbox {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Long id;

    private String aggregateType;       // Represents the type the event is created for

    private String aggregateId;         // Represents the ID of the aggregate root (e.g. orderId)

    private String eventType;           // Stores topci name

    @Column(columnDefinition = "TEXT")
    private String payload;

    @Builder.Default
    private Instant createdAt = Instant.now();

    @Builder.Default
    private boolean published = false;
}
