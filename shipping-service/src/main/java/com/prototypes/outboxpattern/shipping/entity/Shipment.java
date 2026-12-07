package com.prototypes.outboxpattern.shipping.entity;

import com.prototypes.outboxpattern.shipping.enums.ShippingCarrier;
import com.prototypes.outboxpattern.shipping.enums.ShippingStatus;
import jakarta.persistence.*;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Entity
@Table(name = "shipments")
@Data
@Builder
public class Shipment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @Column(name="order_id", unique = true)
    private int orderId;

    @Column(name = "customer_id")
    private String customerId;

    @Column(name = "shipping_address")
    private String shippingAddress;

    private ShippingStatus status;

    @Column(name ="tracking_number")
    private String trackingNumber;

    private ShippingCarrier carrier;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
