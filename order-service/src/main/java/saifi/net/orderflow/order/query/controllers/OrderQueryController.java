package saifi.net.orderflow.order.query.controllers;

import lombok.extern.slf4j.Slf4j;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.queryhandling.QueryGateway;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import saifi.net.orderflow.order.query.entities.Order;
import saifi.net.orderflow.order.query.queries.GetAllOrdersQuery;
import saifi.net.orderflow.order.query.queries.GetOrderByIdQuery;
import saifi.net.orderflow.order.query.queries.GetOrdersByCustomerQuery;

import java.util.List;
import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/api/orders")
@Slf4j
public class OrderQueryController {

    private final QueryGateway queryGateway;

    public OrderQueryController(QueryGateway queryGateway) {
        this.queryGateway = queryGateway;
    }

    @GetMapping("/{orderId}")
    public CompletableFuture<Order> getOrderById(@PathVariable String orderId) {
        log.info("Querying order by id: {}", orderId);
        return queryGateway.query(new GetOrderByIdQuery(orderId),
                ResponseTypes.instanceOf(Order.class));
    }

    @GetMapping("/customer/{customerId}")
    public CompletableFuture<List<Order>> getOrdersByCustomer(@PathVariable String customerId) {
        log.info("Querying orders for customer: {}", customerId);
        return queryGateway.query(new GetOrdersByCustomerQuery(customerId),
                ResponseTypes.multipleInstancesOf(Order.class));
    }

    @GetMapping
    public CompletableFuture<List<Order>> getAllOrders() {
        log.info("Querying all orders");
        return queryGateway.query(new GetAllOrdersQuery(),
                ResponseTypes.multipleInstancesOf(Order.class));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<String> handleNotFound(IllegalArgumentException exception) {
        return new ResponseEntity<>(exception.getMessage(), HttpStatus.NOT_FOUND);
    }
}
