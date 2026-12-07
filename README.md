# Transactional Outbox Pattern Demo

A small Spring Boot microservices project that reproduces the **dual write problem** and fixes it with the **Transactional Outbox Pattern**.

The Order Service saves an order and must tell the Shipping Service about it through Kafka. The repo contains both versions:

- **Error-prone:** saves the order and publishes to Kafka in the same method. Events can get lost, or sent for orders that were rolled back.
- **Outbox (default):** saves the order and its event to an `outbox` table in one database transaction. A scheduled relay publishes the event to Kafka afterwards.

![Outbox flow](assets/outbox-flow.png)

## How it works

1. `POST /api/v1/orders` saves the order and an `outbox` row in the **same transaction**. Either both are saved or neither is.
2. `OrdersOutboxProcessorService` polls for unpublished rows every 100 ms, oldest first, and sends them to the `order-created` topic.
   - It waits for Kafka to acknowledge each send before marking the row as published.
   - It stops at the first failure so events stay in order. The failed row is retried on the next poll.
3. The Shipping Service consumes `order-created` and creates a shipment.
   - Delivery is at-least-once, so the consumer skips orders that already have a shipment.
   - A unique constraint on `shipments.order_id` covers concurrent duplicates.

## Services

| Service             | Port | Description                                    |
|---------------------|------|------------------------------------------------|
| `discovery-service` | 8761 | Eureka server                                  |
| `order-service`     | 9002 | Creates orders, writes to the outbox, runs the relay |
| `shipping-service`  | 9003 | Consumes `order-created`, creates shipments    |
| PostgreSQL          | 5500 | Databases `orders` and `shipping`              |
| Kafka (KRaft)       | 9092 | Single broker, no ZooKeeper                    |

**Stack:** Java 26, Spring Boot 4.1, Spring Cloud Netflix Eureka, Spring Kafka, Spring Data JPA, PostgreSQL, Apache Kafka.

## Running locally

**Prerequisites:** JDK 26 and Docker. Each service ships with the Maven wrapper, so Maven itself is not needed.

1. Start PostgreSQL and Kafka:

   ```bash
   docker compose up -d
   ```

   The `orders` and `shipping` databases are created on first start by [.docker/postgres-init/01-databases.sql](.docker/postgres-init/01-databases.sql).

2. Start the services, each in its own terminal, discovery first:

   ```bash
   cd discovery-service && ./mvnw spring-boot:run
   cd order-service     && ./mvnw spring-boot:run
   cd shipping-service  && ./mvnw spring-boot:run
   ```

   On Windows use `mvnw.cmd` instead of `./mvnw`.

> Tables use `ddl-auto=create-drop`, so they are recreated every time a service restarts.

## Trying it out

Create an order:

```bash
curl -X POST http://localhost:9002/api/v1/orders \
  -H "Content-Type: application/json" \
  -d '{
        "customerId": "C-101",
        "productId": "P-501",
        "productName": "Mechanical Keyboard",
        "productPrice": 4999,
        "productQuantity": 1,
        "shippingAddress": "221B Baker Street"
      }'
```

Check the outbox and the resulting shipment:

```bash
docker exec -it outbox-pattern-postgres psql -U postgres -d orders   -c "SELECT id, aggregate_id, event_type, published, published_at FROM outbox;"
docker exec -it outbox-pattern-postgres psql -U postgres -d shipping -c "SELECT order_id, status, carrier, tracking_number FROM shipments;"
```

### Failure scenarios to try

- **Broker down:** run `docker compose stop kafka`, create a few orders, then `docker compose start kafka`. The orders save, the outbox rows stay unpublished, and the shipments appear once Kafka is back.
- **Duplicate event:** set a published row back to `published = false` in the `outbox` table. The relay sends it again and the Shipping Service skips it.

### Switching to the error-prone version

Both implementations of `OrderService` are beans; the one marked `@Primary` is used. To run the broken version, move `@Primary` from [OrderServiceImpl](order-service/src/main/java/com/prototypes/outboxpattern/orders/service/order/OrderServiceImpl.java) to [OrderServiceErrorProneImpl](order-service/src/main/java/com/prototypes/outboxpattern/orders/service/order/OrderServiceErrorProneImpl.java) and restart the Order Service.

The error-prone version throws an exception for any order priced above 100000, after the event has already been sent. Place such an order and you get a `500`, no order, and a shipment for an order that doesn't exist.

## Configuration

Relay settings in [order-service/src/main/resources/application.properties](order-service/src/main/resources/application.properties):

| Property                 | Default | Description                                   |
|--------------------------|---------|-----------------------------------------------|
| `outbox.poll-interval-ms`| `100`   | Delay between relay runs                      |
| `outbox.retries`         | `3`     | Send attempts per event before the relay stops for this run |
| `outbox.send-timeout-ms` | `5000`  | How long to wait for Kafka to acknowledge a send |

## Not production-ready

This is a demo. Before using the pattern in production you would also want to:

- Clean up or archive old published outbox rows.
- Make sure several Order Service instances don't publish the same rows, for example with `SELECT ... FOR UPDATE SKIP LOCKED`.
- Replace `create-drop` with real schema migrations.

## Further reading

A longer write-up of the problem and the fix: [One Lost Event and the Outbox Pattern](blog/one-lost-event-and-the-outbox-pattern.md).
