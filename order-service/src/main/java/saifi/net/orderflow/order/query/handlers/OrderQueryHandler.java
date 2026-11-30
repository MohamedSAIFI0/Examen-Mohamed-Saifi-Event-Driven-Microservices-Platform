package saifi.net.orderflow.order.query.handlers;

import lombok.extern.slf4j.Slf4j;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.stereotype.Service;
import saifi.net.orderflow.order.query.entities.Order;
import saifi.net.orderflow.order.query.queries.GetAllOrdersQuery;
import saifi.net.orderflow.order.query.queries.GetOrderByIdQuery;
import saifi.net.orderflow.order.query.queries.GetOrdersByCustomerQuery;
import saifi.net.orderflow.order.query.repositories.OrderRepository;

import java.util.List;

@Service
@Slf4j
public class OrderQueryHandler {

    private final OrderRepository orderRepository;

    public OrderQueryHandler(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @QueryHandler
    public Order handle(GetOrderByIdQuery query) {
        log.info("Handling GetOrderByIdQuery for id: {}", query.getOrderId());
        return orderRepository.findById(query.getOrderId())
                .orElseThrow(() -> new IllegalArgumentException("Order not found with id: " + query.getOrderId()));
    }

    @QueryHandler
    public List<Order> handle(GetOrdersByCustomerQuery query) {
        log.info("Handling GetOrdersByCustomerQuery for customerId: {}", query.getCustomerId());
        return orderRepository.findByCustomerId(query.getCustomerId());
    }

    @QueryHandler
    public List<Order> handle(GetAllOrdersQuery query) {
        log.info("Handling GetAllOrdersQuery");
        return orderRepository.findAll();
    }
}
