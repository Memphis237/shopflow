package com.shopflow.order.event;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.event.TransactionPhase;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderEventPublisher {
    public static final String TOPIC = "order-events";
    private final KafkaTemplate<String, OrderEvent> kafka;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void publish(OrderEvent event) {
        try {
            kafka.send(TOPIC, event.orderId().toString(), event).whenComplete((result, ex) -> {
                if (ex != null) log.error("Échec publication {}", event.eventId(), ex);
                else log.info("Événement {} publié, partition {}", event.eventId(), result.getRecordMetadata().partition());
            });
        } catch (RuntimeException ex) {
            log.error("Échec publication {}", event.eventId(), ex);
        }
    }
}
