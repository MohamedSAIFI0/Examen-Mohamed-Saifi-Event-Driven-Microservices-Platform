package saifi.net.orderflow.inventory.commands.aggregates;

import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.modelling.command.AggregateLifecycle;
import org.axonframework.spring.stereotype.Aggregate;
import saifi.net.orderflow.common.enums.ProductStatus;
import saifi.net.orderflow.inventory.commands.commands.ChangeProductStatusCommand;
import saifi.net.orderflow.inventory.commands.commands.CreateProductCommand;
import saifi.net.orderflow.inventory.commands.commands.UpdateProductStockCommand;
import saifi.net.orderflow.inventory.common.events.ProductCreatedEvent;
import saifi.net.orderflow.inventory.common.events.ProductStatusChangedEvent;
import saifi.net.orderflow.inventory.common.events.ProductStockUpdatedEvent;

@Aggregate
@Slf4j
@Getter
public class ProductAggregate {

    @AggregateIdentifier
    private String productId;
    private String name;
    private double price;
    private int quantity;
    private ProductStatus status;
    private String categoryId;

    public ProductAggregate() {
        // Required by Axon Framework
    }

    // --- Decision: CreateProduct ---
    @CommandHandler
    public ProductAggregate(CreateProductCommand command) {
        log.info("CreateProductCommand received for productId: {}", command.getId());
        if (command.getName() == null || command.getName().trim().isEmpty()) {
            throw new IllegalArgumentException("Product name cannot be empty");
        }
        if (command.getPrice() <= 0) {
            throw new IllegalArgumentException("Product price must be strictly positive");
        }
        if (command.getQuantity() < 0) {
            throw new IllegalArgumentException("Product quantity cannot be negative");
        }
        if (command.getCategoryId() == null || command.getCategoryId().trim().isEmpty()) {
            throw new IllegalArgumentException("Category ID cannot be empty");
        }

        ProductStatus initialStatus = command.getStatus() != null ? command.getStatus() :
                (command.getQuantity() == 0 ? ProductStatus.OUT_OF_STOCK : ProductStatus.AVAILABLE);

        AggregateLifecycle.apply(new ProductCreatedEvent(
                command.getId(),
                command.getName(),
                command.getPrice(),
                command.getQuantity(),
                initialStatus,
                command.getCategoryId()
        ));
    }

    // --- Evolution: ProductCreatedEvent ---
    @EventSourcingHandler
    public void on(ProductCreatedEvent event) {
        log.info("Applying ProductCreatedEvent for productId: {}", event.getProductId());
        this.productId = event.getProductId();
        this.name = event.getName();
        this.price = event.getPrice();
        this.quantity = event.getQuantity();
        this.status = event.getStatus();
        this.categoryId = event.getCategoryId();
    }

    // --- Decision: UpdateProductStock ---
    @CommandHandler
    public void handle(UpdateProductStockCommand command) {
        log.info("UpdateProductStockCommand received for productId: {}, change: {}", command.getId(), command.getQuantityChange());
        if (this.status == ProductStatus.DISCONTINUED) {
            throw new IllegalStateException("Discontinued products cannot be modified or ordered: " + this.productId);
        }
        int newTotal = this.quantity + command.getQuantityChange();
        if (newTotal < 0) {
            throw new IllegalStateException("Insufficient stock for product " + this.productId + ". Available: " + this.quantity + ", requested deduction: " + Math.abs(command.getQuantityChange()));
        }

        AggregateLifecycle.apply(new ProductStockUpdatedEvent(
                command.getId(),
                command.getQuantityChange(),
                newTotal
        ));

        // Auto-update availability status
        if (newTotal == 0 && this.status == ProductStatus.AVAILABLE) {
            AggregateLifecycle.apply(new ProductStatusChangedEvent(command.getId(), ProductStatus.OUT_OF_STOCK));
        } else if (newTotal > 0 && this.status == ProductStatus.OUT_OF_STOCK) {
            AggregateLifecycle.apply(new ProductStatusChangedEvent(command.getId(), ProductStatus.AVAILABLE));
        }
    }

    // --- Evolution: ProductStockUpdatedEvent ---
    @EventSourcingHandler
    public void on(ProductStockUpdatedEvent event) {
        log.info("Applying ProductStockUpdatedEvent for productId: {}, new total: {}", event.getProductId(), event.getNewTotalQuantity());
        this.quantity = event.getNewTotalQuantity();
    }

    // --- Decision: ChangeProductStatus ---
    @CommandHandler
    public void handle(ChangeProductStatusCommand command) {
        log.info("ChangeProductStatusCommand received for productId: {}, newStatus: {}", command.getId(), command.getNewStatus());
        if (this.status == command.getNewStatus()) {
            throw new IllegalArgumentException("Product is already in status: " + command.getNewStatus());
        }
        AggregateLifecycle.apply(new ProductStatusChangedEvent(command.getId(), command.getNewStatus()));
    }

    // --- Evolution: ProductStatusChangedEvent ---
    @EventSourcingHandler
    public void on(ProductStatusChangedEvent event) {
        log.info("Applying ProductStatusChangedEvent for productId: {}, status: {}", event.getProductId(), event.getNewStatus());
        this.status = event.getNewStatus();
    }
}
