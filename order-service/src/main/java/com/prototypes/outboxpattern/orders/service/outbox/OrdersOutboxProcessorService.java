package com.prototypes.outboxpattern.orders.service.outbox;

import com.prototypes.outboxpattern.orders.entity.Outbox;
import com.prototypes.outboxpattern.orders.repository.OutboxRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class OrdersOutboxProcessorService {

    private static final Logger LOGGER = LoggerFactory.getLogger(OrdersOutboxProcessorService.class);

    private final OutboxRepository outboxRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;

    @Value("${outbox.retries:3}")
    private int configuredRetries;

    @Value("${outbox.send-timeout-ms:5000}")
    private long sendTimeoutMs;

    @Scheduled(fixedDelayString = "${outbox.poll-interval-ms:100}")
    public void processOutboxTransactions() {
        List<Outbox> pendingOutboxTransactions = outboxRepository.findTop100ByPublishedFalseOrderByCreatedAtAsc();

        for (Outbox outbox : pendingOutboxTransactions) {
            if (!publish(outbox)) {
                break;
            }
        }
    }

    private boolean publish(Outbox outbox) {
        int retries = configuredRetries;
        while (retries-- > 0) {
            try {
                kafkaTemplate.send(outbox.getEventType(), outbox.getAggregateId(), outbox.getPayload())
                        .get(sendTimeoutMs, TimeUnit.MILLISECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return false;
            } catch (Exception e) {
                if (retries == 0) {
                    LOGGER.error("Outbox event {} ({} -> {}) failed after {} attempts",
                            outbox.getId(), outbox.getAggregateId(), outbox.getEventType(), configuredRetries, e);
                } else {
                    LOGGER.warn("Retrying outbox event {}, failed due to: {}", outbox.getId(), e.getMessage());
                }
                continue;
            }

            outbox.setPublished(true);
            outbox.setPublishedAt(Instant.now());
            outboxRepository.save(outbox);
            return true;
        }
        return false;
    }
}
