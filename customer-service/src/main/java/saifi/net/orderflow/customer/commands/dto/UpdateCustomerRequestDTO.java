package saifi.net.orderflow.customer.commands.dto;

public record UpdateCustomerRequestDTO(
        String name,
        String address,
        String email,
        String phone
) {}
