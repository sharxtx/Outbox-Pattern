package com.prototypes.outboxpattern.shipping.consumer;

import com.prototypes.outboxpattern.shipping.DTO.payloads.OrderCreatedMessageDTO;
import com.prototypes.outboxpattern.shipping.entity.Shipment;
import com.prototypes.outboxpattern.shipping.enums.ShippingCarrier;
import com.prototypes.outboxpattern.shipping.enums.ShippingStatus;
import com.prototypes.outboxpattern.shipping.repository.ShipmentRepository;
import org.apache.commons.lang3.RandomStringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Random;

@Component
public class OrderCreatedConsumer {

    @Autowired
    private ShipmentRepository shipmentRepository;

    @KafkaListener(topics = "order-created", groupId = "ship-order")
    public void shipCreatedOrderConsumer(OrderCreatedMessageDTO orderCreatedMessageDTO) {
        System.out.println("Message received: " + orderCreatedMessageDTO);

        // Outbox delivers at-least-once, so the same order can show up more than once
        if (shipmentRepository.existsByOrderId(orderCreatedMessageDTO.getOrderId())) {
            System.out.println("Shipment already exists for order " + orderCreatedMessageDTO.getOrderId() + ", skipping");
            return;
        }

        shipmentRepository.save(
                Shipment.builder()
                        .orderId(orderCreatedMessageDTO.getOrderId())
                        .customerId(orderCreatedMessageDTO.getCustomerId())
                        .shippingAddress(orderCreatedMessageDTO.getShippingAddress())
                        .status(ShippingStatus.PACKING)
                        .carrier(ShippingCarrier.values()[new Random().nextInt(ShippingCarrier.values().length)])
                        .trackingNumber(RandomStringUtils.secure().nextAlphanumeric(6))
                        .createdAt(LocalDateTime.now())
                        .updatedAt(LocalDateTime.now())
                        .build()
        );
    }
}
