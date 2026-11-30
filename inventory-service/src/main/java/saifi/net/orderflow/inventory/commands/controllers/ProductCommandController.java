package saifi.net.orderflow.inventory.commands.controllers;

import lombok.extern.slf4j.Slf4j;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.eventsourcing.eventstore.EventStore;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import saifi.net.orderflow.inventory.commands.commands.ChangeProductStatusCommand;
import saifi.net.orderflow.inventory.commands.commands.CreateProductCommand;
import saifi.net.orderflow.inventory.commands.commands.UpdateProductStockCommand;
import saifi.net.orderflow.inventory.commands.dto.ChangeStatusRequestDTO;
import saifi.net.orderflow.inventory.commands.dto.CreateProductRequestDTO;
import saifi.net.orderflow.inventory.commands.dto.UpdateStockRequestDTO;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

@RestController
@RequestMapping("/api/inventory/products/commands")
@Slf4j
public class ProductCommandController {

    private final CommandGateway commandGateway;
    private final EventStore eventStore;

    public ProductCommandController(CommandGateway commandGateway, EventStore eventStore) {
        this.commandGateway = commandGateway;
        this.eventStore = eventStore;
    }

    @PostMapping
    public CompletableFuture<String> createProduct(@RequestBody CreateProductRequestDTO request) {
        String productId = UUID.randomUUID().toString();
        log.info("Dispatching CreateProductCommand for productId: {}", productId);
        return commandGateway.send(new CreateProductCommand(
                productId,
                request.name(),
                request.price(),
                request.quantity(),
                request.status(),
                request.categoryId()
        ));
    }

    @PostMapping("/{productId}/stock")
    public CompletableFuture<String> updateStock(@PathVariable String productId,
                                                 @RequestBody UpdateStockRequestDTO request) {
        log.info("Dispatching UpdateProductStockCommand for productId: {}, delta: {}", productId, request.quantityChange());
        return commandGateway.send(new UpdateProductStockCommand(
                productId,
                request.quantityChange()
        ));
    }

    @PutMapping("/{productId}/status")
    public CompletableFuture<String> changeStatus(@PathVariable String productId,
                                                  @RequestBody ChangeStatusRequestDTO request) {
        log.info("Dispatching ChangeProductStatusCommand for productId: {}, status: {}", productId, request.status());
        return commandGateway.send(new ChangeProductStatusCommand(
                productId,
                request.status()
        ));
    }

    @GetMapping("/events/{productId}")
    public Stream<?> getProductEvents(@PathVariable String productId) {
        log.info("Reading event store for productId: {}", productId);
        return eventStore.readEvents(productId).asStream();
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<String> handleException(Exception exception) {
        log.error("Product command execution error: {}", exception.getMessage());
        return new ResponseEntity<>(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
    }
}
