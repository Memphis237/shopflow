package com.shopflow.notification.event;
import com.shopflow.notification.dto.NotificationRequest;
import com.shopflow.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
@Component
@RequiredArgsConstructor
public class OrderEventsListener {
    private final NotificationService notifications;
    @KafkaListener(topics = "order-events", groupId = "notification")
    public void onEvent(OrderEvent event) {
        String state = event.type() == OrderEvent.Type.CREATED ? "reçue" : "annulée";
        notifications.send(new NotificationRequest(event.customerId() + "@shopflow.example",
                "Commande " + state, "Votre commande " + event.orderId() + " est " + state + ". Total : " + event.total() + " EUR."));
    }
}
