package saifi.net.orderflow.customer.commands.controllers;

import lombok.extern.slf4j.Slf4j;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.eventsourcing.eventstore.EventStore;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import saifi.net.orderflow.customer.commands.commands.CreateCustomerCommand;
import saifi.net.orderflow.customer.commands.commands.DeactivateCustomerCommand;
import saifi.net.orderflow.customer.commands.commands.UpdateCustomerCommand;
import saifi.net.orderflow.customer.commands.dto.CreateCustomerRequestDTO;
import saifi.net.orderflow.customer.commands.dto.UpdateCustomerRequestDTO;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

@RestController
@RequestMapping("/api/customers/commands")
@Slf4j
public class CustomerCommandController {

    private final CommandGateway commandGateway;
    private final EventStore eventStore;

    public CustomerCommandController(CommandGateway commandGateway, EventStore eventStore) {
        this.commandGateway = commandGateway;
        this.eventStore = eventStore;
    }

    @PostMapping
    public CompletableFuture<String> createCustomer(@RequestBody CreateCustomerRequestDTO request) {
        String customerId = UUID.randomUUID().toString();
        log.info("Dispatching CreateCustomerCommand for customerId: {}", customerId);
        return commandGateway.send(new CreateCustomerCommand(
                customerId,
                request.name(),
                request.address(),
                request.email(),
                request.phone()
        ));
    }

    @PutMapping("/{customerId}")
    public CompletableFuture<String> updateCustomer(@PathVariable String customerId,
                                                   @RequestBody UpdateCustomerRequestDTO request) {
        log.info("Dispatching UpdateCustomerCommand for customerId: {}", customerId);
        return commandGateway.send(new UpdateCustomerCommand(
                customerId,
                request.name(),
                request.address(),
                request.email(),
                request.phone()
        ));
    }

    @DeleteMapping("/{customerId}")
    public CompletableFuture<String> deactivateCustomer(@PathVariable String customerId) {
        log.info("Dispatching DeactivateCustomerCommand for customerId: {}", customerId);
        return commandGateway.send(new DeactivateCustomerCommand(customerId));
    }

    @GetMapping("/events/{customerId}")
    public Stream<?> getCustomerEvents(@PathVariable String customerId) {
        log.info("Reading event store for customerId: {}", customerId);
        return eventStore.readEvents(customerId).asStream();
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<String> handleException(Exception exception) {
        log.error("Command execution error: {}", exception.getMessage());
        return new ResponseEntity<>(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
    }
}
