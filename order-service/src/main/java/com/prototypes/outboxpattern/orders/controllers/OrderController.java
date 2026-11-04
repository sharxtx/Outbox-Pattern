package com.prototypes.outboxpattern.orders.controllers;


import com.prototypes.outboxpattern.orders.dto.CreateOrderDTO;
import com.prototypes.outboxpattern.orders.service.order.OrderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.concurrent.ExecutionException;

@RestController
@RequestMapping("/api/v1")
public class OrderController {

    @Autowired
    private OrderService orderService;

    @PostMapping("/orders")
    public ResponseEntity<String> createOrder(@RequestBody CreateOrderDTO createOrderDTO) throws ExecutionException, InterruptedException {
        String message = orderService.createOrder(createOrderDTO);
        return new ResponseEntity<>(message, HttpStatus.OK);
    }
}