package saifi.net.orderflow.inventory.query.handlers;

import lombok.extern.slf4j.Slf4j;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.stereotype.Service;
import saifi.net.orderflow.common.enums.ProductStatus;
import saifi.net.orderflow.inventory.query.dto.ProductAvailabilityResponseDTO;
import saifi.net.orderflow.inventory.query.entities.Category;
import saifi.net.orderflow.inventory.query.entities.Product;
import saifi.net.orderflow.inventory.query.queries.CheckProductAvailabilityQuery;
import saifi.net.orderflow.inventory.query.queries.GetAllCategoriesQuery;
import saifi.net.orderflow.inventory.query.queries.GetAllProductsQuery;
import saifi.net.orderflow.inventory.query.queries.GetProductByIdQuery;
import saifi.net.orderflow.inventory.query.queries.GetProductsByCategoryQuery;
import saifi.net.orderflow.inventory.query.repositories.CategoryRepository;
import saifi.net.orderflow.inventory.query.repositories.ProductRepository;

import java.util.List;
import java.util.Optional;

@Service
@Slf4j
public class InventoryQueryHandler {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    public InventoryQueryHandler(ProductRepository productRepository, CategoryRepository categoryRepository) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
    }

    @QueryHandler
    public Product handle(GetProductByIdQuery query) {
        log.info("Handling GetProductByIdQuery for id: {}", query.getProductId());
        return productRepository.findById(query.getProductId())
                .orElseThrow(() -> new IllegalArgumentException("Product not found with id: " + query.getProductId()));
    }

    @QueryHandler
    public List<Product> handle(GetAllProductsQuery query) {
        log.info("Handling GetAllProductsQuery");
        return productRepository.findAll();
    }

    @QueryHandler
    public List<Product> handle(GetProductsByCategoryQuery query) {
        log.info("Handling GetProductsByCategoryQuery for categoryId: {}", query.getCategoryId());
        return productRepository.findByCategoryId(query.getCategoryId());
    }

    @QueryHandler
    public ProductAvailabilityResponseDTO handle(CheckProductAvailabilityQuery query) {
        log.info("Checking availability for product: {}, requested qty: {}", query.getProductId(), query.getRequestedQuantity());
        Optional<Product> optionalProduct = productRepository.findById(query.getProductId());
        if (optionalProduct.isEmpty()) {
            return new ProductAvailabilityResponseDTO(query.getProductId(), false, 0, null, "Product not found");
        }
        Product product = optionalProduct.get();
        if (product.getStatus() == ProductStatus.DISCONTINUED) {
            return new ProductAvailabilityResponseDTO(query.getProductId(), false, product.getQuantity(), product.getStatus(), "Product is DISCONTINUED");
        }
        if (product.getStatus() == ProductStatus.OUT_OF_STOCK || product.getQuantity() < query.getRequestedQuantity()) {
            return new ProductAvailabilityResponseDTO(query.getProductId(), false, product.getQuantity(), product.getStatus(), "Insufficient stock");
        }
        return new ProductAvailabilityResponseDTO(query.getProductId(), true, product.getQuantity(), product.getStatus(), "Product available");
    }

    @QueryHandler
    public List<Category> handle(GetAllCategoriesQuery query) {
        log.info("Handling GetAllCategoriesQuery");
        return categoryRepository.findAll();
    }
}
