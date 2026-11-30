package saifi.net.orderflow.order.saga;

import lombok.extern.slf4j.Slf4j;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.modelling.saga.EndSaga;
import org.axonframework.modelling.saga.SagaEventHandler;
import org.axonframework.modelling.saga.StartSaga;
import org.axonframework.spring.stereotype.Saga;
import org.springframework.beans.factory.annotation.Autowired;
import saifi.net.orderflow.order.commands.commands.ActivateOrderCommand;
import saifi.net.orderflow.order.commands.commands.CancelOrderCommand;
import saifi.net.orderflow.order.common.events.OrderActivatedEvent;
import saifi.net.orderflow.order.common.events.OrderCancelledEvent;
import saifi.net.orderflow.order.common.events.OrderCreatedEvent;
import saifi.net.orderflow.order.common.model.OrderLineVO;
import saifi.net.orderflow.order.feign.CustomerRestClient;
import saifi.net.orderflow.order.feign.InventoryRestClient;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Saga
@Slf4j
public class OrderManagementSaga {

    @Autowired
    private transient CommandGateway commandGateway;

    @Autowired
    private transient CustomerRestClient customerRestClient;

    @Autowired
    private transient InventoryRestClient inventoryRestClient;

    private String orderId;
    private final List<OrderLineVO> successfullyReservedLines = new ArrayList<>();

    @StartSaga
    @SagaEventHandler(associationProperty = "orderId")
    public void handle(OrderCreatedEvent event) {
        this.orderId = event.getOrderId();
        log.info("Saga started for Order ID: {}, Customer ID: {}", this.orderId, event.getCustomerId());

        // Step 1: Validate Customer existence
        try {
            if (customerRestClient != null) {
                Map<String, Object> customer = customerRestClient.getCustomerById(event.getCustomerId());
                if (customer == null || customer.isEmpty()) {
                    log.warn("Customer {} not found. Compensating by cancelling order.", event.getCustomerId());
                    commandGateway.send(new CancelOrderCommand(this.orderId, "Customer not found: " + event.getCustomerId()));
                    return;
                }
            }
        } catch (Exception ex) {
            log.warn("Failed customer verification for {}: {}. Cancelling order.", event.getCustomerId(), ex.getMessage());
            commandGateway.send(new CancelOrderCommand(this.orderId, "Customer service check failed: " + ex.getMessage()));
            return;
        }

        // Step 2: Validate Stock & Reserve each product
        if (inventoryRestClient != null) {
            for (OrderLineVO line : event.getOrderLines()) {
                try {
                    Map<String, Object> availability = inventoryRestClient.checkAvailability(line.getProductId(), line.getQuantity());
                    boolean available = availability != null && Boolean.TRUE.equals(availability.get("available"));
                    if (!available) {
                        String msg = availability != null ? (String) availability.get("message") : "Unavailable";
                        log.warn("Product {} unavailable: {}. Triggering compensation.", line.getProductId(), msg);
                        compensateReservedStock();
                        commandGateway.send(new CancelOrderCommand(this.orderId, "Insufficient stock for product " + line.getProductId() + ": " + msg));
                        return;
                    }

                    // Reserve stock: deduct quantity
                    inventoryRestClient.updateStock(line.getProductId(), Map.of("quantityChange", -line.getQuantity()));
                    successfullyReservedLines.add(line);
                } catch (Exception ex) {
                    log.error("Stock reservation error for product {}: {}. Triggering compensation.", line.getProductId(), ex.getMessage());
                    compensateReservedStock();
                    commandGateway.send(new CancelOrderCommand(this.orderId, "Stock reservation failed: " + ex.getMessage()));
                    return;
                }
            }
        }

        // Step 3: All validations passed -> Activate Order
        log.info("All checks passed for Order ID: {}. Dispatching ActivateOrderCommand.", this.orderId);
        commandGateway.send(new ActivateOrderCommand(this.orderId));
    }

    private void compensateReservedStock() {
        if (inventoryRestClient == null) return;
        for (OrderLineVO reserved : successfullyReservedLines) {
            try {
                log.info("Compensating stock: returning {} units of product {}", reserved.getQuantity(), reserved.getProductId());
                inventoryRestClient.updateStock(reserved.getProductId(), Map.of("quantityChange", reserved.getQuantity()));
            } catch (Exception ex) {
                log.error("Failed compensation for product {}: {}", reserved.getProductId(), ex.getMessage());
            }
        }
        successfullyReservedLines.clear();
    }

    @SagaEventHandler(associationProperty = "orderId")
    @EndSaga
    public void handle(OrderActivatedEvent event) {
        log.info("Saga completed successfully: Order {} is ACTIVATED", event.getOrderId());
    }

    @SagaEventHandler(associationProperty = "orderId")
    @EndSaga
    public void handle(OrderCancelledEvent event) {
        log.info("Saga ended: Order {} was CANCELLED. Reason: {}", event.getOrderId(), event.getReason());
    }
}
