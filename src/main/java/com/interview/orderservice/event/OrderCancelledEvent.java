package com.interview.orderservice.event;

import java.time.LocalDateTime;

public record OrderCancelledEvent(
        Long orderId,
        LocalDateTime occurredAt
) {}
