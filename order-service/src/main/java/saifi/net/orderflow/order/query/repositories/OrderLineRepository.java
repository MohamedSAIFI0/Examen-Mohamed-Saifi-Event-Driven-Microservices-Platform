package saifi.net.orderflow.order.query.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import saifi.net.orderflow.order.query.entities.OrderLine;

import java.util.List;

@Repository
public interface OrderLineRepository extends JpaRepository<OrderLine, String> {
    List<OrderLine> findByProductId(String productId);
}
