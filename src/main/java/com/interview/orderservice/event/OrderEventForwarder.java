package com.interview.orderservice.event;

import com.interview.orderservice.config.JmsConfig;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class OrderEventForwarder {

    private final JmsTemplate jmsTemplate;

    public OrderEventForwarder(JmsTemplate jmsTemplate) {
        this.jmsTemplate = jmsTemplate;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderPlaced(OrderPlacedEvent event) {
        jmsTemplate.convertAndSend(JmsConfig.QUEUE_ORDERS_PLACED, event);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderCancelled(OrderCancelledEvent event) {
        jmsTemplate.convertAndSend(JmsConfig.QUEUE_ORDERS_CANCELLED, event);
    }
}
