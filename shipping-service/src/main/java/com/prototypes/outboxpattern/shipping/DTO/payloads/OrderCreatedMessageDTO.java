package com.prototypes.outboxpattern.shipping.DTO.payloads;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

@JsonIgnoreProperties(ignoreUnknown = true)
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
