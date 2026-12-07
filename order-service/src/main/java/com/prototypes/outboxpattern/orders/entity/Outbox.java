package com.prototypes.outboxpattern.orders.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

@Entity
@Table(name = "outbox", indexes = @Index(name = "idx_outbox_unpublished", columnList = "published, createdAt"))
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Data
@Builder
public class Outbox {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Long id;

    private String aggregateType;       // Represents the type the event is created for

    private String aggregateId;         // Represents the ID of the aggregate root (e.g. orderId), also used as the kafka key

    private String eventType;           // Stores topic name

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private String payload;

    @Builder.Default
    private Instant createdAt = Instant.now();

    @Builder.Default
    private boolean published = false;

    private Instant publishedAt;
}
