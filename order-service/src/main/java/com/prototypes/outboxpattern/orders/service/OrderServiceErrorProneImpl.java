package com.prototypes.outboxpattern.orders.service;

import com.prototypes.outboxpattern.orders.dto.CreateOrderDTO;
import com.prototypes.outboxpattern.orders.dto.payloads.OrderCreatedMessageDTO;
import com.prototypes.outboxpattern.orders.entity.Order;
import com.prototypes.outboxpattern.orders.repository.OrderRepository;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Random;
import java.util.concurrent.ExecutionException;

@Service
@ConditionalOnProperty(name = "order.service.mode", havingValue = "error-prone")
public class OrderServiceErrorProneImpl implements OrderService {

    private static final Logger LOGGER = LoggerFactory.getLogger(OrderServiceErrorProneImpl.class);

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private KafkaTemplate<String, OrderCreatedMessageDTO> kafkaTemplate;

    private final Random random = new Random();

    @Override
    @Transactional
    public String createOrder(CreateOrderDTO createOrderDTO) {
        Order order = Order.builder()
                .customerId(createOrderDTO.getCustomerId())
                .productId(createOrderDTO.getProductId())
                .productName(createOrderDTO.getProductName())
                .orderPrice(createOrderDTO.getProductPrice())
                .orderQuantity(createOrderDTO.getProductQuantity())
                .shippingAddress(createOrderDTO.getShippingAddress())
                .orderDate(Instant.now().toString())
                .orderStatus("CREATED")
                .build();

        order = orderRepository.save(order);

        OrderCreatedMessageDTO orderCreatedMessageDTO = new OrderCreatedMessageDTO();
        orderCreatedMessageDTO.setEventId(java.util.UUID.randomUUID().toString());
        orderCreatedMessageDTO.setOrderId(order.getOrderId());
        orderCreatedMessageDTO.setCustomerId(order.getCustomerId());
        orderCreatedMessageDTO.setProductId(order.getProductId());
        orderCreatedMessageDTO.setOrderAmount(order.getOrderPrice());
        orderCreatedMessageDTO.setShippingAddress(order.getShippingAddress());
        orderCreatedMessageDTO.setTimestamp(Instant.now().toString());

        kafkaTemplate.send("order-created", orderCreatedMessageDTO);

        if(order.getOrderPrice() > 100000) throw new RuntimeException("A Runtime exception occurred");

        return String.format("Order created Successfully with order id: %d", order.getOrderId());
    }
}
