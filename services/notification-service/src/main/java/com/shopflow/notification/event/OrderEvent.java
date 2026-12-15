package com.shopflow.notification.event;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderEvent(UUID eventId, Type type, Long orderId, String customerId,
                         BigDecimal total, List<Line> lines, Instant occurredAt) {
    public enum Type { CREATED, CANCELLED }
    public record Line(Long productId, int quantity) {}
}
