package com.prototypes.outboxpattern.orders.service.order;

import com.prototypes.outboxpattern.orders.dto.CreateOrderDTO;
import com.prototypes.outboxpattern.orders.dto.payloads.OrderCreatedMessageDTO;
import com.prototypes.outboxpattern.orders.entity.Order;
import com.prototypes.outboxpattern.orders.entity.Outbox;
import com.prototypes.outboxpattern.orders.repository.OrderRepository;
import com.prototypes.outboxpattern.orders.repository.OutboxRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
//@ConditionalOnProperty(name = "order.service.mode", havingValue = "default", matchIfMissing = true)
@Primary
public class OrderServiceImpl implements OrderService {

    private static final Logger LOGGER = LoggerFactory.getLogger(OrderServiceImpl.class);

    private final OrderRepository orderRepository;

    private final KafkaTemplate<String, OrderCreatedMessageDTO> kafkaTemplate;

    private final OutboxRepository outboxRepository;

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

        outboxRepository.save(Outbox.builder()
                .aggregateType("Order")
                .aggregateId(String.valueOf(order.getOrderId()))
                .eventType("order-created")
                .payload(orderCreatedMessageDTO)
                .build());

//        kafkaTemplate.send("order-created", orderCreatedMessageDTO);

        return String.format("Order created Successfully with order id: %d", order.getOrderId());
    }

}
