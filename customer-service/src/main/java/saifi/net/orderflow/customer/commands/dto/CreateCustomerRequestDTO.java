package saifi.net.orderflow.customer.commands.dto;

public record CreateCustomerRequestDTO(
        String name,
        String address,
        String email,
        String phone
) {}
