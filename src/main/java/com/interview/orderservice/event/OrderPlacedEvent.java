package com.interview.orderservice.event;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record OrderPlacedEvent(
        Long orderId,
        BigDecimal totalAmount,
        int itemCount,
        LocalDateTime occurredAt
) {}
