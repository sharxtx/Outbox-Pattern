package com.prototypes.outboxpattern.orders.dto.payloads;

import lombok.Data;

@Data
public class OrderCreatedMessageDTO {
    private String eventId;
    private int orderId;
    private String customerId;
    private String productId;
    private double orderAmount;
    private String shippingAddress;
    private String timestamp;
}
