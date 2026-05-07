package com.interview.orderservice.service;

import com.interview.orderservice.dto.request.PlaceOrderRequest;
import com.interview.orderservice.dto.response.OrderResponse;
import com.interview.orderservice.entity.*;
import com.interview.orderservice.event.OrderCancelledEvent;
import com.interview.orderservice.event.OrderPlacedEvent;
import com.interview.orderservice.exception.InsufficientStockException;
import com.interview.orderservice.exception.InvalidOrderStateException;
import com.interview.orderservice.exception.ResourceNotFoundException;
import com.interview.orderservice.repository.OrderRepository;
import com.interview.orderservice.repository.ProductRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final ApplicationEventPublisher eventPublisher;

    public OrderService(OrderRepository orderRepository,
                        ProductRepository productRepository,
                        ApplicationEventPublisher eventPublisher) {
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public OrderResponse place(PlaceOrderRequest req) {
        List<Long> productIds = req.items().stream()
                .map(i -> i.productId())
                .toList();

        Map<Long, Product> productMap = productRepository.findAllById(productIds)
                .stream()
                .collect(Collectors.toMap(Product::getId, p -> p));

        for (var itemReq : req.items()) {
            if (!productMap.containsKey(itemReq.productId())) {
                throw new ResourceNotFoundException("Product not found: " + itemReq.productId());
            }
        }

        List<OrderItem> items = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;

        for (var itemReq : req.items()) {
            Product product = productMap.get(itemReq.productId());

            int updated = productRepository.decrementStock(product.getId(), itemReq.quantity());
            if (updated == 0) {
                throw new InsufficientStockException(
                        "Insufficient stock for product '" + product.getName() + "'" +
                        " (requested: " + itemReq.quantity() + ", available: " + product.getStockQuantity() + ")"
                );
            }

            OrderItem item = new OrderItem();
            item.setProduct(product);
            item.setQuantity(itemReq.quantity());
            item.setUnitPrice(product.getPrice());
            items.add(item);

            total = total.add(product.getPrice().multiply(BigDecimal.valueOf(itemReq.quantity())));
        }

        Order order = new Order();
        order.setTotalAmount(total);
        order.setStatus(OrderStatus.PLACED);

        for (OrderItem item : items) {
            item.setOrder(order);
        }
        order.setItems(items);

        Order saved = orderRepository.save(order);
        eventPublisher.publishEvent(
                new OrderPlacedEvent(saved.getId(), saved.getTotalAmount(), items.size(), LocalDateTime.now()));
        return OrderResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public OrderResponse getById(Long id) {
        Order order = orderRepository.findByIdWithItems(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + id));
        return OrderResponse.from(order);
    }

    @Transactional
    public OrderResponse cancel(Long id) {
        Order order = orderRepository.findByIdWithItems(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + id));

        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new InvalidOrderStateException("Order " + id + " is already cancelled");
        }

        order.setStatus(OrderStatus.CANCELLED);

        for (OrderItem item : order.getItems()) {
            productRepository.incrementStock(item.getProduct().getId(), item.getQuantity());
        }

        Order saved = orderRepository.save(order);
        eventPublisher.publishEvent(new OrderCancelledEvent(saved.getId(), LocalDateTime.now()));
        return OrderResponse.from(saved);
    }
}
