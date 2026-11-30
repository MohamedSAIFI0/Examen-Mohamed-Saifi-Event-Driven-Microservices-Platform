package saifi.net.orderflow.inventory.commands.aggregates;

import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.modelling.command.AggregateLifecycle;
import org.axonframework.spring.stereotype.Aggregate;
import saifi.net.orderflow.inventory.commands.commands.CreateCategoryCommand;
import saifi.net.orderflow.inventory.common.events.CategoryCreatedEvent;

@Aggregate
@Slf4j
@Getter
public class CategoryAggregate {

    @AggregateIdentifier
    private String categoryId;
    private String name;
    private String description;

    public CategoryAggregate() {
        // Required by Axon Framework
    }

    @CommandHandler
    public CategoryAggregate(CreateCategoryCommand command) {
        log.info("CreateCategoryCommand received for id: {}", command.getId());
        if (command.getName() == null || command.getName().trim().isEmpty()) {
            throw new IllegalArgumentException("Category name cannot be empty");
        }
        AggregateLifecycle.apply(new CategoryCreatedEvent(
                command.getId(),
                command.getName(),
                command.getDescription()
        ));
    }

    @EventSourcingHandler
    public void on(CategoryCreatedEvent event) {
        log.info("Applying CategoryCreatedEvent for id: {}", event.getCategoryId());
        this.categoryId = event.getCategoryId();
        this.name = event.getName();
        this.description = event.getDescription();
    }
}
