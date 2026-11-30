package saifi.net.orderflow.order.commands.aggregates;

import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.modelling.command.AggregateLifecycle;
import org.axonframework.spring.stereotype.Aggregate;
import saifi.net.orderflow.common.enums.OrderStatus;
import saifi.net.orderflow.order.commands.commands.ActivateOrderCommand;
import saifi.net.orderflow.order.commands.commands.AddOrderLineCommand;
import saifi.net.orderflow.order.commands.commands.CancelOrderCommand;
import saifi.net.orderflow.order.commands.commands.CreateOrderCommand;
import saifi.net.orderflow.order.commands.commands.DeliverOrderCommand;
import saifi.net.orderflow.order.commands.commands.PrepareOrderCommand;
import saifi.net.orderflow.order.commands.commands.ShipOrderCommand;
import saifi.net.orderflow.order.common.events.OrderActivatedEvent;
import saifi.net.orderflow.order.common.events.OrderCancelledEvent;
import saifi.net.orderflow.order.common.events.OrderCreatedEvent;
import saifi.net.orderflow.order.common.events.OrderDeliveredEvent;
import saifi.net.orderflow.order.common.events.OrderInPreparationEvent;
import saifi.net.orderflow.order.common.events.OrderLineAddedEvent;
import saifi.net.orderflow.order.common.events.OrderShippedEvent;
import saifi.net.orderflow.order.common.model.OrderLineVO;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Aggregate
@Slf4j
@Getter
public class OrderAggregate {

    @AggregateIdentifier
    private String orderId;
    private String customerId;
    private Instant orderDate;
    private Instant deliveryDate;
    private String deliveryAddress;
    private OrderStatus status;
    private List<OrderLineVO> orderLines;

    public OrderAggregate() {
        // Required by Axon Framework
    }

    // --- Decision: CreateOrder ---
    @CommandHandler
    public OrderAggregate(CreateOrderCommand command) {
        log.info("CreateOrderCommand received for orderId: {}", command.getId());
        if (command.getCustomerId() == null || command.getCustomerId().trim().isEmpty()) {
            throw new IllegalArgumentException("Customer ID cannot be empty");
        }
        if (command.getOrderLines() == null || command.getOrderLines().isEmpty()) {
            throw new IllegalArgumentException("An order must contain at least one order line");
        }
        for (OrderLineVO line : command.getOrderLines()) {
            if (line.getQuantity() <= 0) {
                throw new IllegalArgumentException("Line quantity must be positive");
            }
            if (line.getUnitPrice() <= 0) {
                throw new IllegalArgumentException("Line unit price must be positive");
            }
        }

        AggregateLifecycle.apply(new OrderCreatedEvent(
                command.getId(),
                command.getCustomerId(),
                Instant.now(),
                command.getDeliveryDate(),
                command.getDeliveryAddress(),
                OrderStatus.CREATED,
                command.getOrderLines()
        ));
    }

    // --- Evolution: OrderCreatedEvent ---
    @EventSourcingHandler
    public void on(OrderCreatedEvent event) {
        log.info("Applying OrderCreatedEvent for orderId: {}", event.getOrderId());
        this.orderId = event.getOrderId();
        this.customerId = event.getCustomerId();
        this.orderDate = event.getOrderDate();
        this.deliveryDate = event.getDeliveryDate();
        this.deliveryAddress = event.getDeliveryAddress();
        this.status = event.getStatus();
        this.orderLines = new ArrayList<>(event.getOrderLines());
    }

    // --- Decision: AddOrderLine ---
    @CommandHandler
    public void handle(AddOrderLineCommand command) {
        log.info("AddOrderLineCommand received for orderId: {}", command.getId());
        if (this.status != OrderStatus.CREATED) {
            throw new IllegalStateException("Cannot add lines to an order in status: " + this.status);
        }
        if (command.getOrderLine() == null || command.getOrderLine().getQuantity() <= 0) {
            throw new IllegalArgumentException("Order line quantity must be strictly positive");
        }
        AggregateLifecycle.apply(new OrderLineAddedEvent(command.getId(), command.getOrderLine()));
    }

    // --- Evolution: OrderLineAddedEvent ---
    @EventSourcingHandler
    public void on(OrderLineAddedEvent event) {
        log.info("Applying OrderLineAddedEvent for orderId: {}", event.getOrderId());
        if (this.orderLines == null) {
            this.orderLines = new ArrayList<>();
        }
        this.orderLines.add(event.getOrderLine());
    }

    // --- Decision: ActivateOrder ---
    @CommandHandler
    public void handle(ActivateOrderCommand command) {
        log.info("ActivateOrderCommand received for orderId: {}", command.getId());
        if (this.status != OrderStatus.CREATED) {
            throw new IllegalStateException("Only orders in CREATED status can be activated. Current status: " + this.status);
        }
        AggregateLifecycle.apply(new OrderActivatedEvent(command.getId(), Instant.now()));
    }

    // --- Evolution: OrderActivatedEvent ---
    @EventSourcingHandler
    public void on(OrderActivatedEvent event) {
        log.info("Applying OrderActivatedEvent for orderId: {}", event.getOrderId());
        this.status = OrderStatus.ACTIVATED;
    }

    // --- Decision: CancelOrder ---
    @CommandHandler
    public void handle(CancelOrderCommand command) {
        log.info("CancelOrderCommand received for orderId: {}, reason: {}", command.getId(), command.getReason());
        if (this.status == OrderStatus.CANCELLED || this.status == OrderStatus.DELIVERED) {
            throw new IllegalStateException("Cannot cancel an order in status: " + this.status);
        }
        AggregateLifecycle.apply(new OrderCancelledEvent(command.getId(), command.getReason(), Instant.now()));
    }

    // --- Evolution: OrderCancelledEvent ---
    @EventSourcingHandler
    public void on(OrderCancelledEvent event) {
        log.info("Applying OrderCancelledEvent for orderId: {}", event.getOrderId());
        this.status = OrderStatus.CANCELLED;
    }

    // --- Decision: PrepareOrder ---
    @CommandHandler
    public void handle(PrepareOrderCommand command) {
        log.info("PrepareOrderCommand received for orderId: {}", command.getId());
        if (this.status != OrderStatus.ACTIVATED) {
            throw new IllegalStateException("Only ACTIVATED orders can enter preparation. Current status: " + this.status);
        }
        AggregateLifecycle.apply(new OrderInPreparationEvent(command.getId(), Instant.now()));
    }

    // --- Evolution: OrderInPreparationEvent ---
    @EventSourcingHandler
    public void on(OrderInPreparationEvent event) {
        log.info("Applying OrderInPreparationEvent for orderId: {}", event.getOrderId());
        this.status = OrderStatus.IN_PREPARATION;
    }

    // --- Decision: ShipOrder ---
    @CommandHandler
    public void handle(ShipOrderCommand command) {
        log.info("ShipOrderCommand received for orderId: {}", command.getId());
        if (this.status != OrderStatus.IN_PREPARATION) {
            throw new IllegalStateException("Only orders in IN_PREPARATION can be shipped. Current status: " + this.status);
        }
        AggregateLifecycle.apply(new OrderShippedEvent(command.getId(), Instant.now()));
    }

    // --- Evolution: OrderShippedEvent ---
    @EventSourcingHandler
    public void on(OrderShippedEvent event) {
        log.info("Applying OrderShippedEvent for orderId: {}", event.getOrderId());
        this.status = OrderStatus.SHIPPED;
    }

    // --- Decision: DeliverOrder ---
    @CommandHandler
    public void handle(DeliverOrderCommand command) {
        log.info("DeliverOrderCommand received for orderId: {}", command.getId());
        if (this.status != OrderStatus.SHIPPED) {
            throw new IllegalStateException("Only orders in SHIPPED status can be delivered. Current status: " + this.status);
        }
        AggregateLifecycle.apply(new OrderDeliveredEvent(command.getId(), Instant.now()));
    }

    // --- Evolution: OrderDeliveredEvent ---
    @EventSourcingHandler
    public void on(OrderDeliveredEvent event) {
        log.info("Applying OrderDeliveredEvent for orderId: {}", event.getOrderId());
        this.status = OrderStatus.DELIVERED;
    }
}
