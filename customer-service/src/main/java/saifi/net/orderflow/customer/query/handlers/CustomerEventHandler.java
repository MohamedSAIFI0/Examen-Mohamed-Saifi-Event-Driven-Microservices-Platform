package saifi.net.orderflow.customer.query.handlers;

import lombok.extern.slf4j.Slf4j;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.eventhandling.EventMessage;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import saifi.net.orderflow.customer.common.events.CustomerCreatedEvent;
import saifi.net.orderflow.customer.common.events.CustomerDeactivatedEvent;
import saifi.net.orderflow.customer.common.events.CustomerUpdatedEvent;
import saifi.net.orderflow.customer.query.entities.Customer;
import saifi.net.orderflow.customer.query.repositories.CustomerRepository;

import java.time.Instant;

@Service
@Slf4j
@Transactional
public class CustomerEventHandler {

    private final CustomerRepository customerRepository;

    public CustomerEventHandler(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    @EventHandler
    public void on(CustomerCreatedEvent event, EventMessage<?> eventMessage) {
        log.info("Projection update: CustomerCreatedEvent for id: {}", event.getCustomerId());
        Customer customer = Customer.builder()
                .id(event.getCustomerId())
                .name(event.getName())
                .address(event.getAddress())
                .email(event.getEmail())
                .phone(event.getPhone())
                .active(true)
                .createdAt(eventMessage.getTimestamp())
                .updatedAt(eventMessage.getTimestamp())
                .build();
        customerRepository.save(customer);
    }

    @EventHandler
    public void on(CustomerUpdatedEvent event, EventMessage<?> eventMessage) {
        log.info("Projection update: CustomerUpdatedEvent for id: {}", event.getCustomerId());
        customerRepository.findById(event.getCustomerId()).ifPresent(customer -> {
            customer.setName(event.getName());
            customer.setAddress(event.getAddress());
            customer.setEmail(event.getEmail());
            customer.setPhone(event.getPhone());
            customer.setUpdatedAt(eventMessage.getTimestamp());
            customerRepository.save(customer);
        });
    }

    @EventHandler
    public void on(CustomerDeactivatedEvent event, EventMessage<?> eventMessage) {
        log.info("Projection update: CustomerDeactivatedEvent for id: {}", event.getCustomerId());
        customerRepository.findById(event.getCustomerId()).ifPresent(customer -> {
            customer.setActive(false);
            customer.setUpdatedAt(eventMessage.getTimestamp());
            customerRepository.save(customer);
        });
    }
}
