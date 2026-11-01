package com.prototypes.outboxpattern.orders.repository;

import com.prototypes.outboxpattern.orders.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface OrderRepository extends JpaRepository<Order, Integer> {
}
