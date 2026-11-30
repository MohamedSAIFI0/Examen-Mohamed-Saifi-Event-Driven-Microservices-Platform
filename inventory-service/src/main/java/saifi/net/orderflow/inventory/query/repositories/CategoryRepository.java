package saifi.net.orderflow.inventory.query.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import saifi.net.orderflow.inventory.query.entities.Category;

@Repository
public interface CategoryRepository extends JpaRepository<Category, String> {
}
