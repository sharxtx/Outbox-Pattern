package com.prototypes.outboxpattern.shipping.repository;

import com.prototypes.outboxpattern.shipping.entity.Shipment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ShipmentRepository extends JpaRepository<Shipment, Integer> {

    boolean existsByOrderId(int orderId);
}
