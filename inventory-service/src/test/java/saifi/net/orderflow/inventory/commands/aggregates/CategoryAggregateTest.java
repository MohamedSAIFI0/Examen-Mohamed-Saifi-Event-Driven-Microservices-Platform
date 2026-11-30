package saifi.net.orderflow.inventory.commands.aggregates;

import org.axonframework.test.aggregate.AggregateTestFixture;
import org.axonframework.test.aggregate.FixtureConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import saifi.net.orderflow.inventory.commands.commands.CreateCategoryCommand;
import saifi.net.orderflow.inventory.common.events.CategoryCreatedEvent;

import java.util.UUID;

public class CategoryAggregateTest {

    private FixtureConfiguration<CategoryAggregate> fixture;

    @BeforeEach
    public void setUp() {
        fixture = new AggregateTestFixture<>(CategoryAggregate.class);
    }

    @Test
    public void givenNoPriorActivity_whenCreateCategory_thenCategoryCreatedEvent() {
        String id = UUID.randomUUID().toString();
        fixture.givenNoPriorActivity()
                .when(new CreateCategoryCommand(id, "Computers", "Laptops and Desktops"))
                .expectSuccessfulHandlerExecution()
                .expectEvents(new CategoryCreatedEvent(id, "Computers", "Laptops and Desktops"));
    }

    @Test
    public void givenBlankName_whenCreateCategory_thenExpectException() {
        String id = UUID.randomUUID().toString();
        fixture.givenNoPriorActivity()
                .when(new CreateCategoryCommand(id, "  ", "Description"))
                .expectException(IllegalArgumentException.class);
    }
}
