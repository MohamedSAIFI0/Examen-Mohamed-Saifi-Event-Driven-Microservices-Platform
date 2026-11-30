package saifi.net.orderflow.order.kafka;

import lombok.extern.slf4j.Slf4j;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import saifi.net.orderflow.common.dto.OrderEventDTO;
import saifi.net.orderflow.common.enums.OrderStatus;
import saifi.net.orderflow.order.common.events.OrderActivatedEvent;
import saifi.net.orderflow.order.query.entities.Order;
import saifi.net.orderflow.order.query.repositories.OrderRepository;

import java.time.Instant;

@Service
@Slf4j
public class OrderKafkaEventPublisher {

    private final KafkaTemplate<String, OrderEventDTO> kafkaTemplate;
    private final OrderRepository orderRepository;
    private final String topicName;

    public OrderKafkaEventPublisher(
            KafkaTemplate<String, OrderEventDTO> kafkaTemplate,
            OrderRepository orderRepository,
            @Value("${orderflow.kafka.topic.order-events:order-events}") String topicName) {
        this.kafkaTemplate = kafkaTemplate;
        this.orderRepository = orderRepository;
        this.topicName = topicName;
    }

    @EventHandler
    public void on(OrderActivatedEvent event) {
        log.info("Kafka Bridge: Intercepted OrderActivatedEvent for orderId: {}", event.getOrderId());
        orderRepository.findById(event.getOrderId()).ifPresentOrElse(order -> {
            OrderEventDTO eventDTO = OrderEventDTO.builder()
                    .orderId(order.getId())
                    .customerId(order.getCustomerId())
                    .status(OrderStatus.ACTIVATED)
                    .totalAmount(order.getTotalAmount())
                    .itemCount(order.getOrderLines() != null ? order.getOrderLines().size() : 0)
                    .timestamp(event.getActivatedAt() != null ? event.getActivatedAt() : Instant.now())
                    .build();

            log.info("Publishing OrderEventDTO to Kafka topic [{}]: {}", topicName, eventDTO);
            kafkaTemplate.send(topicName, order.getId(), eventDTO);
        }, () -> {
            log.warn("Could not find order projection for id: {} to publish to Kafka", event.getOrderId());
        });
    }
}
