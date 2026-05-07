package com.interview.orderservice.dto.response;

import com.interview.orderservice.entity.Order;
import com.interview.orderservice.entity.OrderStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record OrderResponse(
        Long id,
        OrderStatus status,
        BigDecimal totalAmount,
        List<OrderItemResponse> items,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static OrderResponse from(Order order) {
        List<OrderItemResponse> items = order.getItems().stream()
                .map(OrderItemResponse::from)
                .toList();
        return new OrderResponse(
                order.getId(), order.getStatus(), order.getTotalAmount(),
                items, order.getCreatedAt(), order.getUpdatedAt()
        );
    }
}
