package saifi.net.orderflow.inventory.query.handlers;

import lombok.extern.slf4j.Slf4j;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.eventhandling.EventMessage;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import saifi.net.orderflow.inventory.common.events.ProductCreatedEvent;
import saifi.net.orderflow.inventory.common.events.ProductStatusChangedEvent;
import saifi.net.orderflow.inventory.common.events.ProductStockUpdatedEvent;
import saifi.net.orderflow.inventory.query.entities.Product;
import saifi.net.orderflow.inventory.query.repositories.ProductRepository;

@Service
@Slf4j
@Transactional
public class ProductEventHandler {

    private final ProductRepository productRepository;

    public ProductEventHandler(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @EventHandler
    public void on(ProductCreatedEvent event, EventMessage<?> eventMessage) {
        log.info("Projection update: ProductCreatedEvent for id: {}", event.getProductId());
        Product product = Product.builder()
                .id(event.getProductId())
                .name(event.getName())
                .price(event.getPrice())
                .quantity(event.getQuantity())
                .status(event.getStatus())
                .categoryId(event.getCategoryId())
                .createdAt(eventMessage.getTimestamp())
                .updatedAt(eventMessage.getTimestamp())
                .build();
        productRepository.save(product);
    }

    @EventHandler
    public void on(ProductStockUpdatedEvent event, EventMessage<?> eventMessage) {
        log.info("Projection update: ProductStockUpdatedEvent for id: {}, newTotal: {}", event.getProductId(), event.getNewTotalQuantity());
        productRepository.findById(event.getProductId()).ifPresent(product -> {
            product.setQuantity(event.getNewTotalQuantity());
            product.setUpdatedAt(eventMessage.getTimestamp());
            productRepository.save(product);
        });
    }

    @EventHandler
    public void on(ProductStatusChangedEvent event, EventMessage<?> eventMessage) {
        log.info("Projection update: ProductStatusChangedEvent for id: {}, status: {}", event.getProductId(), event.getNewStatus());
        productRepository.findById(event.getProductId()).ifPresent(product -> {
            product.setStatus(event.getNewStatus());
            product.setUpdatedAt(eventMessage.getTimestamp());
            productRepository.save(product);
        });
    }
}
