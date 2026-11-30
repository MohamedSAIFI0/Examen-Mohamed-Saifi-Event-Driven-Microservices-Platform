package saifi.net.orderflow.inventory.commands.aggregates;

import org.axonframework.test.aggregate.AggregateTestFixture;
import org.axonframework.test.aggregate.FixtureConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import saifi.net.orderflow.common.enums.ProductStatus;
import saifi.net.orderflow.inventory.commands.commands.ChangeProductStatusCommand;
import saifi.net.orderflow.inventory.commands.commands.CreateProductCommand;
import saifi.net.orderflow.inventory.commands.commands.UpdateProductStockCommand;
import saifi.net.orderflow.inventory.common.events.ProductCreatedEvent;
import saifi.net.orderflow.inventory.common.events.ProductStatusChangedEvent;
import saifi.net.orderflow.inventory.common.events.ProductStockUpdatedEvent;

import java.util.UUID;

public class ProductAggregateTest {

    private FixtureConfiguration<ProductAggregate> fixture;

    @BeforeEach
    public void setUp() {
        fixture = new AggregateTestFixture<>(ProductAggregate.class);
    }

    @Test
    public void givenNoPriorActivity_whenCreateProduct_thenProductCreatedEvent() {
        String id = UUID.randomUUID().toString();
        fixture.givenNoPriorActivity()
                .when(new CreateProductCommand(id, "MacBook Pro M3", 1999.99, 10, ProductStatus.AVAILABLE, "cat-1"))
                .expectSuccessfulHandlerExecution()
                .expectEvents(new ProductCreatedEvent(id, "MacBook Pro M3", 1999.99, 10, ProductStatus.AVAILABLE, "cat-1"));
    }

    @Test
    public void givenNegativePrice_whenCreateProduct_thenExpectException() {
        String id = UUID.randomUUID().toString();
        fixture.givenNoPriorActivity()
                .when(new CreateProductCommand(id, "MacBook Pro", -50.0, 10, ProductStatus.AVAILABLE, "cat-1"))
                .expectException(IllegalArgumentException.class);
    }

    @Test
    public void givenNegativeQuantity_whenCreateProduct_thenExpectException() {
        String id = UUID.randomUUID().toString();
        fixture.givenNoPriorActivity()
                .when(new CreateProductCommand(id, "MacBook Pro", 1999.99, -5, ProductStatus.AVAILABLE, "cat-1"))
                .expectException(IllegalArgumentException.class);
    }

    @Test
    public void givenProductCreated_whenUpdateStockSufficient_thenProductStockUpdatedEvent() {
        String id = UUID.randomUUID().toString();
        fixture.given(new ProductCreatedEvent(id, "iPhone 16", 999.0, 20, ProductStatus.AVAILABLE, "cat-1"))
                .when(new UpdateProductStockCommand(id, -5))
                .expectSuccessfulHandlerExecution()
                .expectEvents(new ProductStockUpdatedEvent(id, -5, 15));
    }

    @Test
    public void givenProductCreated_whenDeductStockExceedsAvailable_thenExpectException() {
        String id = UUID.randomUUID().toString();
        fixture.given(new ProductCreatedEvent(id, "iPhone 16", 999.0, 5, ProductStatus.AVAILABLE, "cat-1"))
                .when(new UpdateProductStockCommand(id, -10))
                .expectException(IllegalStateException.class);
    }

    @Test
    public void givenProductDiscontinued_whenUpdateStock_thenExpectException() {
        String id = UUID.randomUUID().toString();
        fixture.given(
                new ProductCreatedEvent(id, "iPhone 4", 100.0, 2, ProductStatus.AVAILABLE, "cat-1"),
                new ProductStatusChangedEvent(id, ProductStatus.DISCONTINUED)
        )
                .when(new UpdateProductStockCommand(id, -1))
                .expectException(IllegalStateException.class);
    }

    @Test
    public void givenProductCreated_whenChangeStatus_thenProductStatusChangedEvent() {
        String id = UUID.randomUUID().toString();
        fixture.given(new ProductCreatedEvent(id, "iPad Pro", 899.0, 10, ProductStatus.AVAILABLE, "cat-1"))
                .when(new ChangeProductStatusCommand(id, ProductStatus.IN_PRODUCTION))
                .expectSuccessfulHandlerExecution()
                .expectEvents(new ProductStatusChangedEvent(id, ProductStatus.IN_PRODUCTION));
    }
}
