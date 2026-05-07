package com.interview.orderservice.event;

import com.interview.orderservice.config.JmsConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;

@Component
public class OrderEventListener {

    private static final Logger log = LoggerFactory.getLogger(OrderEventListener.class);

    @JmsListener(destination = JmsConfig.QUEUE_ORDERS_PLACED,
                 containerFactory = "jmsListenerContainerFactory")
    public void onOrderPlaced(OrderPlacedEvent event) {
        log.info("ORDER PLACED — id={}, total={}, items={}", event.orderId(), event.totalAmount(), event.itemCount());
    }

    @JmsListener(destination = JmsConfig.QUEUE_ORDERS_CANCELLED,
                 containerFactory = "jmsListenerContainerFactory")
    public void onOrderCancelled(OrderCancelledEvent event) {
        log.info("ORDER CANCELLED — id={}", event.orderId());
    }
}
