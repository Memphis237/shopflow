package com.shopflow.inventory.event;
import com.shopflow.inventory.model.StockItem;
import com.shopflow.inventory.model.ProcessedEvent;
import com.shopflow.inventory.repository.StockItemRepository;
import com.shopflow.inventory.repository.ProcessedEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.util.Map;
import java.util.TreeMap;
import java.util.HashMap;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderEventsListener {
    private final StockItemRepository stock;
    private final ProcessedEventRepository processed;

    @KafkaListener(topics = "order-events", groupId = "inventory")
    @Transactional
    public void onEvent(OrderEvent event) {
        if (processed.existsById(event.eventId())) {
            log.info("Doublon ignoré : {}", event.eventId());
            return;
        }
        Map<Long, Integer> quantities = new TreeMap<>();
        for (OrderEvent.Line line : event.lines()) {
            if (line.quantity() <= 0) throw new IllegalArgumentException("Quantité invalide");
            quantities.merge(line.productId(), line.quantity(), Math::addExact);
        }
        Map<Long, StockItem> items = new HashMap<>();
        for (var entry : quantities.entrySet()) {
            StockItem item = stock.findById(entry.getKey()).orElse(null);
            if (item == null || (event.type() == OrderEvent.Type.CREATED && !item.canRemove(entry.getValue()))) {
                log.warn("Stock insuffisant ou absent pour produit {}, commande {} : aucune modification", entry.getKey(), event.orderId());
                processed.save(new ProcessedEvent(event.eventId()));
                return;
            }
            items.put(entry.getKey(), item);
        }
        quantities.forEach((id, amount) -> {
            if (event.type() == OrderEvent.Type.CREATED) items.get(id).remove(amount);
            else items.get(id).restore(amount);
        });
        processed.save(new ProcessedEvent(event.eventId()));
        log.info("Stock mis à jour pour événement {}", event.eventId());
    }
}
