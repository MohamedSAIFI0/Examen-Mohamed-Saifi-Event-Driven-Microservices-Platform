package saifi.net.orderflow.customer.query.controllers;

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
import saifi.net.orderflow.customer.query.entities.Customer;
import saifi.net.orderflow.customer.query.queries.GetAllCustomersQuery;
import saifi.net.orderflow.customer.query.queries.GetCustomerByIdQuery;

import java.util.List;
import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/api/customers")
@Slf4j
public class CustomerQueryController {

    private final QueryGateway queryGateway;

    public CustomerQueryController(QueryGateway queryGateway) {
        this.queryGateway = queryGateway;
    }

    @GetMapping("/{customerId}")
    public CompletableFuture<Customer> getCustomerById(@PathVariable String customerId) {
        log.info("Querying customer by id: {}", customerId);
        return queryGateway.query(new GetCustomerByIdQuery(customerId),
                ResponseTypes.instanceOf(Customer.class));
    }

    @GetMapping
    public CompletableFuture<List<Customer>> getAllCustomers() {
        log.info("Querying all customers");
        return queryGateway.query(new GetAllCustomersQuery(),
                ResponseTypes.multipleInstancesOf(Customer.class));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<String> handleNotFound(IllegalArgumentException exception) {
        return new ResponseEntity<>(exception.getMessage(), HttpStatus.NOT_FOUND);
    }
}
