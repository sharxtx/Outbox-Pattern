package com.prototypes.outboxpattern.orders.service.outbox;

import com.prototypes.outboxpattern.orders.entity.Outbox;
import com.prototypes.outboxpattern.orders.repository.OutboxRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class OrdersOutboxProcessorService {

    private final OutboxRepository outboxRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;

    @Value("${outbox.retries:3}")
    private int configuredRetries;

    @Transactional
    @Scheduled(fixedRate = 100) // every 100 ms to be more performant.
    public void processOutboxTransactions() {
        List<Outbox> pendingOutboxTransactions = outboxRepository.findByPublishedFalseOrderByCreatedAtAsc();

        for(Outbox outbox : pendingOutboxTransactions){
            int retires = configuredRetries;
            while(retires-- > 0){
                try {
                    kafkaTemplate.send(outbox.getEventType(), outbox.getPayload()).get(5, TimeUnit.SECONDS);
                    outbox.setPublished(true);
                    outboxRepository.save(outbox);
                    break;
                } catch (Exception e) {
                    if(retires == 0){
                        // Alert someone? escalate and perform the compensation operation
                        System.out.printf("Kafka transaction failed after %d retries with below error message. \n %s", configuredRetries, e.getMessage());
                    } else {
                        // Notify to verify if there is any bug or anything.
                        System.out.printf("Retrying the outbox transaction. Failed due to %s", e.getMessage());
                    }
                }
            }
        }
    }
}
