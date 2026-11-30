package saifi.net.orderflow.order.query.handlers;

import lombok.extern.slf4j.Slf4j;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import saifi.net.orderflow.common.enums.OrderStatus;
import saifi.net.orderflow.order.common.events.OrderActivatedEvent;
import saifi.net.orderflow.order.common.events.OrderCancelledEvent;
import saifi.net.orderflow.order.common.events.OrderCreatedEvent;
import saifi.net.orderflow.order.common.events.OrderDeliveredEvent;
import saifi.net.orderflow.order.common.events.OrderInPreparationEvent;
import saifi.net.orderflow.order.common.events.OrderLineAddedEvent;
import saifi.net.orderflow.order.common.events.OrderShippedEvent;
import saifi.net.orderflow.order.common.model.OrderLineVO;
import saifi.net.orderflow.order.query.entities.Order;
import saifi.net.orderflow.order.query.entities.OrderLine;
import saifi.net.orderflow.order.query.repositories.OrderRepository;

import java.util.ArrayList;

@Service
@Slf4j
@Transactional
public class OrderEventHandler {

    private final OrderRepository orderRepository;

    public OrderEventHandler(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @EventHandler
    public void on(OrderCreatedEvent event) {
        log.info("Projection update: OrderCreatedEvent for id: {}", event.getOrderId());
        Order order = Order.builder()
                .id(event.getOrderId())
                .customerId(event.getCustomerId())
                .orderDate(event.getOrderDate())
                .deliveryDate(event.getDeliveryDate())
                .deliveryAddress(event.getDeliveryAddress())
                .status(event.getStatus())
                .orderLines(new ArrayList<>())
                .totalAmount(0.0)
                .build();

        double total = 0.0;
        if (event.getOrderLines() != null) {
            for (OrderLineVO lineVO : event.getOrderLines()) {
                double lineTotal = lineVO.getQuantity() * lineVO.getUnitPrice() * (1.0 - lineVO.getDiscount());
                total += lineTotal;
                OrderLine line = OrderLine.builder()
                        .id(lineVO.getOrderLineId())
                        .productId(lineVO.getProductId())
                        .quantity(lineVO.getQuantity())
                        .unitPrice(lineVO.getUnitPrice())
                        .discount(lineVO.getDiscount())
                        .lineTotal(lineTotal)
                        .order(order)
                        .build();
                order.addOrderLine(line);
            }
        }
        order.setTotalAmount(total);
        orderRepository.save(order);
    }

    @EventHandler
    public void on(OrderLineAddedEvent event) {
        log.info("Projection update: OrderLineAddedEvent for order: {}", event.getOrderId());
        orderRepository.findById(event.getOrderId()).ifPresent(order -> {
            OrderLineVO lineVO = event.getOrderLine();
            double lineTotal = lineVO.getQuantity() * lineVO.getUnitPrice() * (1.0 - lineVO.getDiscount());
            OrderLine line = OrderLine.builder()
                    .id(lineVO.getOrderLineId())
                    .productId(lineVO.getProductId())
                    .quantity(lineVO.getQuantity())
                    .unitPrice(lineVO.getUnitPrice())
                    .discount(lineVO.getDiscount())
                    .lineTotal(lineTotal)
                    .order(order)
                    .build();
            order.addOrderLine(line);
            order.setTotalAmount(order.getTotalAmount() + lineTotal);
            orderRepository.save(order);
        });
    }

    @EventHandler
    public void on(OrderActivatedEvent event) {
        log.info("Projection update: OrderActivatedEvent for order: {}", event.getOrderId());
        orderRepository.findById(event.getOrderId()).ifPresent(order -> {
            order.setStatus(OrderStatus.ACTIVATED);
            orderRepository.save(order);
        });
    }

    @EventHandler
    public void on(OrderCancelledEvent event) {
        log.info("Projection update: OrderCancelledEvent for order: {}", event.getOrderId());
        orderRepository.findById(event.getOrderId()).ifPresent(order -> {
            order.setStatus(OrderStatus.CANCELLED);
            orderRepository.save(order);
        });
    }

    @EventHandler
    public void on(OrderInPreparationEvent event) {
        log.info("Projection update: OrderInPreparationEvent for order: {}", event.getOrderId());
        orderRepository.findById(event.getOrderId()).ifPresent(order -> {
            order.setStatus(OrderStatus.IN_PREPARATION);
            orderRepository.save(order);
        });
    }

    @EventHandler
    public void on(OrderShippedEvent event) {
        log.info("Projection update: OrderShippedEvent for order: {}", event.getOrderId());
        orderRepository.findById(event.getOrderId()).ifPresent(order -> {
            order.setStatus(OrderStatus.SHIPPED);
            orderRepository.save(order);
        });
    }

    @EventHandler
    public void on(OrderDeliveredEvent event) {
        log.info("Projection update: OrderDeliveredEvent for order: {}", event.getOrderId());
        orderRepository.findById(event.getOrderId()).ifPresent(order -> {
            order.setStatus(OrderStatus.DELIVERED);
            orderRepository.save(order);
        });
    }
}
