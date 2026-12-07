# One Lost Event and the Outbox Pattern

### What one lost message in UAT taught me about dual writes

---

On a client project, one of our services in UAT went down under load. By the time it came back up, an event was gone. The first service had saved the record, and the next one never heard about it.

One message. Not a big deal in UAT. But it pointed at a real gap: we were saving data and publishing an event as two separate steps, and hoping both would work. Most days they did. That day they didn't.

The problem has a name, the **dual write problem**, and so does the fix: the **Transactional Outbox Pattern**.

I can't share the client's code, so I rebuilt the problem with a simpler example: an **Order Service** that saves orders and a **Shipping Service** that ships them. The real system used SQS; the demo uses Kafka because it runs on my laptop without a fight. The problem is the same either way.

---

## The code that looked fine

```java
@Transactional
public String createOrder(CreateOrderDTO dto) {
    Order order = orderRepository.save(buildOrder(dto));      // writes to database

    kafkaTemplate.send("order-created",
            String.valueOf(order.getOrderId()),
            objectMapper.writeValueAsString(buildEvent(order))); // writes to Kafka

    return "Order created with id: " + order.getOrderId();
}
```

It has `@Transactional` on it, so it feels safe. It isn't. That annotation only covers the database. Kafka has no idea a transaction exists and can't be rolled back with it. So this method is really doing two separate writes and hoping for the best.

When one of them fails, you land in one of two places.

**1. The order is saved, but the event is lost.** This is what happened to us. The database commits, the publish doesn't go through, and nothing retries it. The customer gets "Order placed!" and the Shipping Service never finds out. Here, order 307 exists but has no shipment:

![Order 307 exists but has no shipment](../assets/order-created-missing-shipping.png)

No errors, no alerts. Just a customer refreshing a tracking page that's never going to update.

**2. The event goes out, but the order is rolled back.** The opposite case. The event is sent, then something later in the method throws, and the database rolls back. I forced this in the demo by throwing an exception for any order over ₹1,00,000, then ordered a ₹1,14,900 MacBook Air (in the demo, sadly). The API returned a `500`, but look at the tables:

![Orders table has one row, shipments table has two](../assets/runtime-expection-in-order-service.png)

One order, two shipments. Shipment #2 belongs to an order that doesn't exist.

The quick fixes don't really help. Publishing after the commit just moves the gap. Retrying in a try/catch doesn't survive a crash. Distributed transactions work on paper and hurt in practice. The root issue is that **you can't write to two systems atomically**, so the fix is to stop trying.

---

## The fix: write once, publish later

Instead of sending to Kafka from the business logic, save the event to an `outbox` table in the **same database** and the **same transaction** as the order:

```java
@Transactional
public String createOrder(CreateOrderDTO dto) {
    Order order = orderRepository.save(buildOrder(dto));

    outboxRepository.save(Outbox.builder()
            .aggregateId(String.valueOf(order.getOrderId()))
            .eventType("order-created")
            .payload(objectMapper.writeValueAsString(buildEvent(order)))
            .build());

    return "Order created with id: " + order.getOrderId();
}
```

Now there's only one write, to one system. Either the order and its event are both saved, or neither is. If the service crashes a second later, the event is still sitting safely in the table.

![Outbox flow: the order and its event are saved in one transaction, a relay publishes the event to Kafka, and the Shipping Service skips orders it already shipped](../assets/outbox-flow.png)

A separate scheduled job (the relay) picks up unpublished rows and sends them to Kafka:

```java
@Scheduled(fixedDelayString = "${outbox.poll-interval-ms:100}")
public void processOutboxTransactions() {
    for (Outbox outbox : outboxRepository.findTop100ByPublishedFalseOrderByCreatedAtAsc()) {
        if (!publish(outbox)) break;   // keep events in order
    }
}
```

Two details I got wrong the first time:

- **Wait for Kafka to confirm.** `kafkaTemplate.send()` returns immediately. If you mark the row as published without calling `.get()` on the result, you're marking it published before Kafka actually has it. 
- **Stop at the first failure.** If one event fails, don't skip ahead to the next one, or "order cancelled" might arrive before "order created". The failed row stays in the table and gets retried on the next run.

If the broker is down for a while, nothing is lost. Rows pile up in the outbox and go out once it's back. That's exactly the case that bit us in UAT.

---

## The catch: sometimes twice

What if the relay sends an event, Kafka confirms it, and the service crashes before marking the row as published? On restart, it sends the same event again.

The outbox gives you **at-least-once** delivery, which is a polite way of saying "sometimes twice". That's a much better problem than "sometimes never", but the consumer has to handle it:

```java
@KafkaListener(topics = "order-created", groupId = "ship-order")
public void shipCreatedOrderConsumer(OrderCreatedMessageDTO event) {
    if (shipmentRepository.existsByOrderId(event.getOrderId())) {
        return;   // already shipped, ignore the duplicate
    }
    shipmentRepository.save(Shipment.builder().orderId(event.getOrderId()).build());
}
```

Plus a `unique` constraint on `order_id` in the shipments table, because two threads can pass that `if` check at the same time. The check is for convenience; the constraint is for correctness.

---

## The result

Same tests, new code:

- **Broker down:** orders keep saving, and shipments show up a little late once it's back.
- **Exception mid-order:** the order and its event roll back together. No ghost shipment.
- **Duplicate event:** the Shipping Service ignores it.

![Every order has exactly one shipment](../assets/success-scenario.png)

Every order has one shipment, and every shipment has a real order.

It isn't free. You add a table, a background job and a little delay. Before going to production you'll also want to clean up old outbox rows and make sure two instances don't publish the same rows (`SELECT ... FOR UPDATE SKIP LOCKED` works well for that).

But the main lesson stuck with me: the moment your code writes to two systems, you have a consistency problem, even if it looks perfectly innocent. We were lucky to find ours in UAT. That's what UAT is for.

---

*The full code, including the broken version, is on my GitHub. Run `docker compose up` and break it yourself.*

*Written by me, restructured with AI.*

**Tags:** Microservices · Kafka · Spring Boot · System Design · Distributed Systems
