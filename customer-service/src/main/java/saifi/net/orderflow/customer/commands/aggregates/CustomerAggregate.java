package saifi.net.orderflow.customer.commands.aggregates;

import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.modelling.command.AggregateLifecycle;
import org.axonframework.spring.stereotype.Aggregate;
import saifi.net.orderflow.customer.commands.commands.CreateCustomerCommand;
import saifi.net.orderflow.customer.commands.commands.DeactivateCustomerCommand;
import saifi.net.orderflow.customer.commands.commands.UpdateCustomerCommand;
import saifi.net.orderflow.customer.common.events.CustomerCreatedEvent;
import saifi.net.orderflow.customer.common.events.CustomerDeactivatedEvent;
import saifi.net.orderflow.customer.common.events.CustomerUpdatedEvent;

@Aggregate
@Slf4j
@Getter
public class CustomerAggregate {

    @AggregateIdentifier
    private String customerId;
    private String name;
    private String address;
    private String email;
    private String phone;
    private boolean active;

    public CustomerAggregate() {
        // Required by Axon Framework
    }

    // --- Decision: CreateCustomer ---
    @CommandHandler
    public CustomerAggregate(CreateCustomerCommand command) {
        log.info("CreateCustomerCommand received for customerId: {}", command.getId());
        if (command.getName() == null || command.getName().trim().isEmpty()) {
            throw new IllegalArgumentException("Customer name cannot be empty");
        }
        if (command.getEmail() == null || !command.getEmail().contains("@")) {
            throw new IllegalArgumentException("A valid customer email is required");
        }
        AggregateLifecycle.apply(new CustomerCreatedEvent(
                command.getId(),
                command.getName(),
                command.getAddress(),
                command.getEmail(),
                command.getPhone()
        ));
    }

    // --- Evolution: CustomerCreatedEvent ---
    @EventSourcingHandler
    public void on(CustomerCreatedEvent event) {
        log.info("Applying CustomerCreatedEvent for customerId: {}", event.getCustomerId());
        this.customerId = event.getCustomerId();
        this.name = event.getName();
        this.address = event.getAddress();
        this.email = event.getEmail();
        this.phone = event.getPhone();
        this.active = true;
    }

    // --- Decision: UpdateCustomer ---
    @CommandHandler
    public void handle(UpdateCustomerCommand command) {
        log.info("UpdateCustomerCommand received for customerId: {}", command.getId());
        if (!this.active) {
            throw new IllegalStateException("Cannot update a deactivated customer: " + this.customerId);
        }
        if (command.getName() == null || command.getName().trim().isEmpty()) {
            throw new IllegalArgumentException("Customer name cannot be empty");
        }
        if (command.getEmail() == null || !command.getEmail().contains("@")) {
            throw new IllegalArgumentException("A valid customer email is required");
        }
        AggregateLifecycle.apply(new CustomerUpdatedEvent(
                command.getId(),
                command.getName(),
                command.getAddress(),
                command.getEmail(),
                command.getPhone()
        ));
    }

    // --- Evolution: CustomerUpdatedEvent ---
    @EventSourcingHandler
    public void on(CustomerUpdatedEvent event) {
        log.info("Applying CustomerUpdatedEvent for customerId: {}", event.getCustomerId());
        this.name = event.getName();
        this.address = event.getAddress();
        this.email = event.getEmail();
        this.phone = event.getPhone();
    }

    // --- Decision: DeactivateCustomer ---
    @CommandHandler
    public void handle(DeactivateCustomerCommand command) {
        log.info("DeactivateCustomerCommand received for customerId: {}", command.getId());
        if (!this.active) {
            throw new IllegalStateException("Customer " + this.customerId + " is already deactivated");
        }
        AggregateLifecycle.apply(new CustomerDeactivatedEvent(command.getId()));
    }

    // --- Evolution: CustomerDeactivatedEvent ---
    @EventSourcingHandler
    public void on(CustomerDeactivatedEvent event) {
        log.info("Applying CustomerDeactivatedEvent for customerId: {}", event.getCustomerId());
        this.active = false;
    }
}
