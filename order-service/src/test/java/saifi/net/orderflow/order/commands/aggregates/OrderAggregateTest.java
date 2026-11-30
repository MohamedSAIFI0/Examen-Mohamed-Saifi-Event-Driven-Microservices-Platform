package saifi.net.orderflow.order.commands.aggregates;

import org.axonframework.test.aggregate.AggregateTestFixture;
import org.axonframework.test.aggregate.FixtureConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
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
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.axonframework.test.matchers.Matchers.andNoMore;
import static org.axonframework.test.matchers.Matchers.exactSequenceOf;
import static org.axonframework.test.matchers.Matchers.predicate;

public class OrderAggregateTest {

    private FixtureConfiguration<OrderAggregate> fixture;

    @BeforeEach
    public void setUp() {
        fixture = new AggregateTestFixture<>(OrderAggregate.class);
    }

    @Test
    public void givenNoPriorActivity_whenCreateOrder_thenOrderCreatedEvent() {
        String id = UUID.randomUUID().toString();
        List<OrderLineVO> lines = List.of(new OrderLineVO("l-1", "prod-1", 2, 50.0, 0.0));
        fixture.givenNoPriorActivity()
                .when(new CreateOrderCommand(id, "cust-1", Instant.now(), "Casablanca", lines))
                .expectSuccessfulHandlerExecution()
                .expectEventsMatching(exactSequenceOf(
                        predicate(event -> {
                            if (event.getPayload() instanceof OrderCreatedEvent e) {
                                return e.getOrderId().equals(id)
                                        && e.getCustomerId().equals("cust-1")
                                        && e.getStatus() == OrderStatus.CREATED
                                        && e.getOrderLines().size() == 1;
                            }
                            return false;
                        }),
                        andNoMore()
                ));
    }

    @Test
    public void givenEmptyCustomer_whenCreateOrder_thenExpectException() {
        String id = UUID.randomUUID().toString();
        List<OrderLineVO> lines = List.of(new OrderLineVO("l-1", "prod-1", 1, 10.0, 0.0));
        fixture.givenNoPriorActivity()
                .when(new CreateOrderCommand(id, "", Instant.now(), "Casablanca", lines))
                .expectException(IllegalArgumentException.class);
    }

    @Test
    public void givenEmptyLines_whenCreateOrder_thenExpectException() {
        String id = UUID.randomUUID().toString();
        fixture.givenNoPriorActivity()
                .when(new CreateOrderCommand(id, "cust-1", Instant.now(), "Casablanca", Collections.emptyList()))
                .expectException(IllegalArgumentException.class);
    }

    @Test
    public void givenNegativeQuantityLine_whenCreateOrder_thenExpectException() {
        String id = UUID.randomUUID().toString();
        List<OrderLineVO> lines = List.of(new OrderLineVO("l-1", "prod-1", -1, 10.0, 0.0));
        fixture.givenNoPriorActivity()
                .when(new CreateOrderCommand(id, "cust-1", Instant.now(), "Casablanca", lines))
                .expectException(IllegalArgumentException.class);
    }

    @Test
    public void givenOrderCreated_whenAddOrderLine_thenOrderLineAddedEvent() {
        String id = UUID.randomUUID().toString();
        List<OrderLineVO> initialLines = List.of(new OrderLineVO("l-1", "prod-1", 1, 10.0, 0.0));
        OrderLineVO newLine = new OrderLineVO("l-2", "prod-2", 3, 25.0, 0.1);

        fixture.given(new OrderCreatedEvent(id, "cust-1", Instant.now(), Instant.now(), "Casablanca", OrderStatus.CREATED, initialLines))
                .when(new AddOrderLineCommand(id, newLine))
                .expectSuccessfulHandlerExecution()
                .expectEvents(new OrderLineAddedEvent(id, newLine));
    }

    @Test
    public void givenOrderCreated_whenActivateOrder_thenOrderActivatedEvent() {
        String id = UUID.randomUUID().toString();
        List<OrderLineVO> lines = List.of(new OrderLineVO("l-1", "prod-1", 1, 10.0, 0.0));
        fixture.given(new OrderCreatedEvent(id, "cust-1", Instant.now(), Instant.now(), "Casablanca", OrderStatus.CREATED, lines))
                .when(new ActivateOrderCommand(id))
                .expectSuccessfulHandlerExecution()
                .expectEventsMatching(exactSequenceOf(
                        predicate(event -> event.getPayload() instanceof OrderActivatedEvent e && e.getOrderId().equals(id)),
                        andNoMore()
                ));
    }

    @Test
    public void givenOrderActivated_whenAddOrderLine_thenExpectException() {
        String id = UUID.randomUUID().toString();
        List<OrderLineVO> lines = List.of(new OrderLineVO("l-1", "prod-1", 1, 10.0, 0.0));
        fixture.given(
                new OrderCreatedEvent(id, "cust-1", Instant.now(), Instant.now(), "Casablanca", OrderStatus.CREATED, lines),
                new OrderActivatedEvent(id, Instant.now())
        )
                .when(new AddOrderLineCommand(id, new OrderLineVO("l-2", "prod-2", 1, 10.0, 0.0)))
                .expectException(IllegalStateException.class);
    }

    @Test
    public void givenOrderCreated_whenCancelOrder_thenOrderCancelledEvent() {
        String id = UUID.randomUUID().toString();
        List<OrderLineVO> lines = List.of(new OrderLineVO("l-1", "prod-1", 1, 10.0, 0.0));
        fixture.given(new OrderCreatedEvent(id, "cust-1", Instant.now(), Instant.now(), "Casablanca", OrderStatus.CREATED, lines))
                .when(new CancelOrderCommand(id, "Customer requested cancellation"))
                .expectSuccessfulHandlerExecution()
                .expectEventsMatching(exactSequenceOf(
                        predicate(event -> event.getPayload() instanceof OrderCancelledEvent e
                                && e.getOrderId().equals(id)
                                && e.getReason().equals("Customer requested cancellation")),
                        andNoMore()
                ));
    }

    @Test
    public void givenOrderCancelled_whenCancelAgain_thenExpectException() {
        String id = UUID.randomUUID().toString();
        List<OrderLineVO> lines = List.of(new OrderLineVO("l-1", "prod-1", 1, 10.0, 0.0));
        fixture.given(
                new OrderCreatedEvent(id, "cust-1", Instant.now(), Instant.now(), "Casablanca", OrderStatus.CREATED, lines),
                new OrderCancelledEvent(id, "Already cancelled", Instant.now())
        )
                .when(new CancelOrderCommand(id, "Cancel again"))
                .expectException(IllegalStateException.class);
    }

    @Test
    public void givenOrderActivated_whenPrepareOrder_thenOrderInPreparationEvent() {
        String id = UUID.randomUUID().toString();
        List<OrderLineVO> lines = List.of(new OrderLineVO("l-1", "prod-1", 1, 10.0, 0.0));
        fixture.given(
                new OrderCreatedEvent(id, "cust-1", Instant.now(), Instant.now(), "Casablanca", OrderStatus.CREATED, lines),
                new OrderActivatedEvent(id, Instant.now())
        )
                .when(new PrepareOrderCommand(id))
                .expectSuccessfulHandlerExecution()
                .expectEventsMatching(exactSequenceOf(
                        predicate(event -> event.getPayload() instanceof OrderInPreparationEvent e && e.getOrderId().equals(id)),
                        andNoMore()
                ));
    }

    @Test
    public void givenOrderInPreparation_whenShipOrder_thenOrderShippedEvent() {
        String id = UUID.randomUUID().toString();
        List<OrderLineVO> lines = List.of(new OrderLineVO("l-1", "prod-1", 1, 10.0, 0.0));
        fixture.given(
                new OrderCreatedEvent(id, "cust-1", Instant.now(), Instant.now(), "Casablanca", OrderStatus.CREATED, lines),
                new OrderActivatedEvent(id, Instant.now()),
                new OrderInPreparationEvent(id, Instant.now())
        )
                .when(new ShipOrderCommand(id))
                .expectSuccessfulHandlerExecution()
                .expectEventsMatching(exactSequenceOf(
                        predicate(event -> event.getPayload() instanceof OrderShippedEvent e && e.getOrderId().equals(id)),
                        andNoMore()
                ));
    }

    @Test
    public void givenOrderShipped_whenDeliverOrder_thenOrderDeliveredEvent() {
        String id = UUID.randomUUID().toString();
        List<OrderLineVO> lines = List.of(new OrderLineVO("l-1", "prod-1", 1, 10.0, 0.0));
        fixture.given(
                new OrderCreatedEvent(id, "cust-1", Instant.now(), Instant.now(), "Casablanca", OrderStatus.CREATED, lines),
                new OrderActivatedEvent(id, Instant.now()),
                new OrderInPreparationEvent(id, Instant.now()),
                new OrderShippedEvent(id, Instant.now())
        )
                .when(new DeliverOrderCommand(id))
                .expectSuccessfulHandlerExecution()
                .expectEventsMatching(exactSequenceOf(
                        predicate(event -> event.getPayload() instanceof OrderDeliveredEvent e && e.getOrderId().equals(id)),
                        andNoMore()
                ));
    }
}
