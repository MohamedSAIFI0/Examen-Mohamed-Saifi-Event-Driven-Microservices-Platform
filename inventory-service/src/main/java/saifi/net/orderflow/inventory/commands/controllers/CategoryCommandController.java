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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import saifi.net.orderflow.inventory.commands.commands.CreateCategoryCommand;
import saifi.net.orderflow.inventory.commands.dto.CreateCategoryRequestDTO;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

@RestController
@RequestMapping("/api/inventory/categories/commands")
@Slf4j
public class CategoryCommandController {

    private final CommandGateway commandGateway;
    private final EventStore eventStore;

    public CategoryCommandController(CommandGateway commandGateway, EventStore eventStore) {
        this.commandGateway = commandGateway;
        this.eventStore = eventStore;
    }

    @PostMapping
    public CompletableFuture<String> createCategory(@RequestBody CreateCategoryRequestDTO request) {
        String categoryId = UUID.randomUUID().toString();
        log.info("Dispatching CreateCategoryCommand for categoryId: {}", categoryId);
        return commandGateway.send(new CreateCategoryCommand(
                categoryId,
                request.name(),
                request.description()
        ));
    }

    @GetMapping("/events/{categoryId}")
    public Stream<?> getCategoryEvents(@PathVariable String categoryId) {
        log.info("Reading event store for categoryId: {}", categoryId);
        return eventStore.readEvents(categoryId).asStream();
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<String> handleException(Exception exception) {
        log.error("Category command execution error: {}", exception.getMessage());
        return new ResponseEntity<>(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
    }
}
