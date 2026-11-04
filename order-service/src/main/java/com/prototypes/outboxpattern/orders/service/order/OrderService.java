package com.prototypes.outboxpattern.orders.service.order;

import com.prototypes.outboxpattern.orders.dto.CreateOrderDTO;

public interface OrderService {
    String createOrder(CreateOrderDTO createOrderDTO);
}
