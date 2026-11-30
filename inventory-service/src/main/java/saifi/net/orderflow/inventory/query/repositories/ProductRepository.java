package saifi.net.orderflow.inventory.query.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import saifi.net.orderflow.common.enums.ProductStatus;
import saifi.net.orderflow.inventory.query.entities.Product;

import java.util.List;

@Repository
public interface ProductRepository extends JpaRepository<Product, String> {
    List<Product> findByCategoryId(String categoryId);
    List<Product> findByStatus(ProductStatus status);
}
