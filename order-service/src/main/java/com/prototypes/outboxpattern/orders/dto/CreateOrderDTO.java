package com.prototypes.outboxpattern.orders.dto;

import lombok.Data;

@Data
public class CreateOrderDTO {
    private String customerId;
    private String productId;
    private String productName;
    private double productPrice;
    private int productQuantity;
    private String shippingAddress;
}
