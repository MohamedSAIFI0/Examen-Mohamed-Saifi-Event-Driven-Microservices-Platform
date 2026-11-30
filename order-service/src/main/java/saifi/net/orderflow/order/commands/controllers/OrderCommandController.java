package saifi.net.orderflow.order.commands.controllers;

import lombok.extern.slf4j.Slf4j;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.eventsourcing.eventstore.EventStore;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import saifi.net.orderflow.order.commands.commands.AddOrderLineCommand;
import saifi.net.orderflow.order.commands.commands.CancelOrderCommand;
import saifi.net.orderflow.order.commands.commands.CreateOrderCommand;
import saifi.net.orderflow.order.commands.commands.DeliverOrderCommand;
import saifi.net.orderflow.order.commands.commands.PrepareOrderCommand;
import saifi.net.orderflow.order.commands.commands.ShipOrderCommand;
import saifi.net.orderflow.order.commands.dto.AddOrderLineRequestDTO;
import saifi.net.orderflow.order.commands.dto.CancelOrderRequestDTO;
import saifi.net.orderflow.order.commands.dto.CreateOrderRequestDTO;
import saifi.net.orderflow.order.common.model.OrderLineVO;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@RestController
@RequestMapping("/api/orders/commands")
@Slf4j
public class OrderCommandController {

    private final CommandGateway commandGateway;
    private final EventStore eventStore;

    public OrderCommandController(CommandGateway commandGateway, EventStore eventStore) {
        this.commandGateway = commandGateway;
        this.eventStore = eventStore;
    }

    @PostMapping
    public CompletableFuture<String> createOrder(@RequestBody CreateOrderRequestDTO request) {
        String orderId = UUID.randomUUID().toString();
        log.info("Dispatching CreateOrderCommand for orderId: {}", orderId);
        List<OrderLineVO> lines = request.orderLines().stream()
                .map(l -> new OrderLineVO(
                        UUID.randomUUID().toString(),
                        l.productId(),
                        l.quantity(),
                        l.unitPrice(),
                        l.discount()
                ))
                .collect(Collectors.toList());

        return commandGateway.send(new CreateOrderCommand(
                orderId,
                request.customerId(),
                request.deliveryDate(),
                request.deliveryAddress(),
                lines
        ));
    }

    @PostMapping("/{orderId}/lines")
    public CompletableFuture<String> addOrderLine(@PathVariable String orderId,
                                                  @RequestBody AddOrderLineRequestDTO request) {
        log.info("Dispatching AddOrderLineCommand for orderId: {}", orderId);
        OrderLineVO line = new OrderLineVO(
                UUID.randomUUID().toString(),
                request.productId(),
                request.quantity(),
                request.unitPrice(),
                request.discount()
        );
        return commandGateway.send(new AddOrderLineCommand(orderId, line));
    }

    @PostMapping("/{orderId}/cancel")
    public CompletableFuture<String> cancelOrder(@PathVariable String orderId,
                                                 @RequestBody(required = false) CancelOrderRequestDTO request) {
        String reason = (request != null && request.reason() != null) ? request.reason() : "Cancelled by user";
        log.info("Dispatching CancelOrderCommand for orderId: {}, reason: {}", orderId, reason);
        return commandGateway.send(new CancelOrderCommand(orderId, reason));
    }

    @PostMapping("/{orderId}/prepare")
    public CompletableFuture<String> prepareOrder(@PathVariable String orderId) {
        log.info("Dispatching PrepareOrderCommand for orderId: {}", orderId);
        return commandGateway.send(new PrepareOrderCommand(orderId));
    }

    @PostMapping("/{orderId}/ship")
    public CompletableFuture<String> shipOrder(@PathVariable String orderId) {
        log.info("Dispatching ShipOrderCommand for orderId: {}", orderId);
        return commandGateway.send(new ShipOrderCommand(orderId));
    }

    @PostMapping("/{orderId}/deliver")
    public CompletableFuture<String> deliverOrder(@PathVariable String orderId) {
        log.info("Dispatching DeliverOrderCommand for orderId: {}", orderId);
        return commandGateway.send(new DeliverOrderCommand(orderId));
    }

    @GetMapping("/events/{orderId}")
    public Stream<?> getOrderEvents(@PathVariable String orderId) {
        log.info("Reading event store for orderId: {}", orderId);
        return eventStore.readEvents(orderId).asStream();
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<String> handleException(Exception exception) {
        log.error("Order command execution error: {}", exception.getMessage());
        return new ResponseEntity<>(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
    }
}
