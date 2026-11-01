package com.prototypes.outboxpattern.orders.service;

import com.prototypes.outboxpattern.orders.dto.CreateOrderDTO;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.concurrent.ExecutionException;

public interface OrderService {
    String createOrder(CreateOrderDTO createOrderDTO);
}
