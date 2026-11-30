package saifi.net.orderflow.inventory.query.controllers;

import lombok.extern.slf4j.Slf4j;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.queryhandling.QueryGateway;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import saifi.net.orderflow.inventory.query.dto.ProductAvailabilityResponseDTO;
import saifi.net.orderflow.inventory.query.entities.Product;
import saifi.net.orderflow.inventory.query.queries.CheckProductAvailabilityQuery;
import saifi.net.orderflow.inventory.query.queries.GetAllProductsQuery;
import saifi.net.orderflow.inventory.query.queries.GetProductByIdQuery;
import saifi.net.orderflow.inventory.query.queries.GetProductsByCategoryQuery;

import java.util.List;
import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/api/inventory/products")
@Slf4j
public class ProductQueryController {

    private final QueryGateway queryGateway;

    public ProductQueryController(QueryGateway queryGateway) {
        this.queryGateway = queryGateway;
    }

    @GetMapping("/{productId}")
    public CompletableFuture<Product> getProductById(@PathVariable String productId) {
        log.info("Querying product by id: {}", productId);
        return queryGateway.query(new GetProductByIdQuery(productId),
                ResponseTypes.instanceOf(Product.class));
    }

    @GetMapping
    public CompletableFuture<List<Product>> getAllProducts() {
        log.info("Querying all products");
        return queryGateway.query(new GetAllProductsQuery(),
                ResponseTypes.multipleInstancesOf(Product.class));
    }

    @GetMapping("/category/{categoryId}")
    public CompletableFuture<List<Product>> getProductsByCategory(@PathVariable String categoryId) {
        log.info("Querying products by category: {}", categoryId);
        return queryGateway.query(new GetProductsByCategoryQuery(categoryId),
                ResponseTypes.multipleInstancesOf(Product.class));
    }

    @GetMapping("/{productId}/availability")
    public CompletableFuture<ProductAvailabilityResponseDTO> checkAvailability(
            @PathVariable String productId,
            @RequestParam(defaultValue = "1") int quantity) {
        log.info("Checking availability for product: {}, qty: {}", productId, quantity);
        return queryGateway.query(new CheckProductAvailabilityQuery(productId, quantity),
                ResponseTypes.instanceOf(ProductAvailabilityResponseDTO.class));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<String> handleNotFound(IllegalArgumentException exception) {
        return new ResponseEntity<>(exception.getMessage(), HttpStatus.NOT_FOUND);
    }
}
