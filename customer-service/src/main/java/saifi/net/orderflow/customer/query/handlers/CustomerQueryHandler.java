package saifi.net.orderflow.customer.query.handlers;

import lombok.extern.slf4j.Slf4j;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.stereotype.Service;
import saifi.net.orderflow.customer.query.entities.Customer;
import saifi.net.orderflow.customer.query.queries.GetAllCustomersQuery;
import saifi.net.orderflow.customer.query.queries.GetCustomerByIdQuery;
import saifi.net.orderflow.customer.query.repositories.CustomerRepository;

import java.util.List;

@Service
@Slf4j
public class CustomerQueryHandler {

    private final CustomerRepository customerRepository;

    public CustomerQueryHandler(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    @QueryHandler
    public Customer handle(GetCustomerByIdQuery query) {
        log.info("Handling GetCustomerByIdQuery for id: {}", query.getCustomerId());
        return customerRepository.findById(query.getCustomerId())
                .orElseThrow(() -> new IllegalArgumentException("Customer not found with id: " + query.getCustomerId()));
    }

    @QueryHandler
    public List<Customer> handle(GetAllCustomersQuery query) {
        log.info("Handling GetAllCustomersQuery");
        return customerRepository.findAll();
    }
}
