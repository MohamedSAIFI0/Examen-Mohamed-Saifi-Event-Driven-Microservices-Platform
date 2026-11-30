package saifi.net.orderflow.customer.commands.aggregates;

import org.axonframework.test.aggregate.AggregateTestFixture;
import org.axonframework.test.aggregate.FixtureConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import saifi.net.orderflow.customer.commands.commands.CreateCustomerCommand;
import saifi.net.orderflow.customer.commands.commands.DeactivateCustomerCommand;
import saifi.net.orderflow.customer.commands.commands.UpdateCustomerCommand;
import saifi.net.orderflow.customer.common.events.CustomerCreatedEvent;
import saifi.net.orderflow.customer.common.events.CustomerDeactivatedEvent;
import saifi.net.orderflow.customer.common.events.CustomerUpdatedEvent;

import java.util.UUID;

public class CustomerAggregateTest {

    private FixtureConfiguration<CustomerAggregate> fixture;

    @BeforeEach
    public void setUp() {
        fixture = new AggregateTestFixture<>(CustomerAggregate.class);
    }

    @Test
    public void givenNoPriorActivity_whenCreateCustomerCommand_thenCustomerCreatedEvent() {
        String id = UUID.randomUUID().toString();
        fixture.givenNoPriorActivity()
                .when(new CreateCustomerCommand(id, "Mohamed Saifi", "Casablanca, Morocco", "saifi@example.com", "+212600000000"))
                .expectSuccessfulHandlerExecution()
                .expectEvents(new CustomerCreatedEvent(id, "Mohamed Saifi", "Casablanca, Morocco", "saifi@example.com", "+212600000000"));
    }

    @Test
    public void givenInvalidEmail_whenCreateCustomerCommand_thenExpectException() {
        String id = UUID.randomUUID().toString();
        fixture.givenNoPriorActivity()
                .when(new CreateCustomerCommand(id, "Mohamed Saifi", "Casablanca", "invalid-email-address", "+212600000000"))
                .expectException(IllegalArgumentException.class);
    }

    @Test
    public void givenBlankName_whenCreateCustomerCommand_thenExpectException() {
        String id = UUID.randomUUID().toString();
        fixture.givenNoPriorActivity()
                .when(new CreateCustomerCommand(id, "   ", "Casablanca", "saifi@example.com", "+212600000000"))
                .expectException(IllegalArgumentException.class);
    }

    @Test
    public void givenCustomerCreated_whenUpdateCustomerCommand_thenCustomerUpdatedEvent() {
        String id = UUID.randomUUID().toString();
        fixture.given(new CustomerCreatedEvent(id, "Mohamed Saifi", "Casablanca", "saifi@example.com", "+212600000000"))
                .when(new UpdateCustomerCommand(id, "Mohamed Saifi Updated", "Rabat, Morocco", "saifi.new@example.com", "+212611111111"))
                .expectSuccessfulHandlerExecution()
                .expectEvents(new CustomerUpdatedEvent(id, "Mohamed Saifi Updated", "Rabat, Morocco", "saifi.new@example.com", "+212611111111"));
    }

    @Test
    public void givenCustomerCreated_whenDeactivateCustomerCommand_thenCustomerDeactivatedEvent() {
        String id = UUID.randomUUID().toString();
        fixture.given(new CustomerCreatedEvent(id, "Mohamed Saifi", "Casablanca", "saifi@example.com", "+212600000000"))
                .when(new DeactivateCustomerCommand(id))
                .expectSuccessfulHandlerExecution()
                .expectEvents(new CustomerDeactivatedEvent(id));
    }

    @Test
    public void givenCustomerDeactivated_whenDeactivateAgain_thenExpectException() {
        String id = UUID.randomUUID().toString();
        fixture.given(
                new CustomerCreatedEvent(id, "Mohamed Saifi", "Casablanca", "saifi@example.com", "+212600000000"),
                new CustomerDeactivatedEvent(id)
        )
                .when(new DeactivateCustomerCommand(id))
                .expectException(IllegalStateException.class);
    }

    @Test
    public void givenCustomerDeactivated_whenUpdateCustomer_thenExpectException() {
        String id = UUID.randomUUID().toString();
        fixture.given(
                new CustomerCreatedEvent(id, "Mohamed Saifi", "Casablanca", "saifi@example.com", "+212600000000"),
                new CustomerDeactivatedEvent(id)
        )
                .when(new UpdateCustomerCommand(id, "New Name", "New Address", "new@example.com", "+212600000000"))
                .expectException(IllegalStateException.class);
    }
}
