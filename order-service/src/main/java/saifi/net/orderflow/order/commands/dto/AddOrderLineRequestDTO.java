package saifi.net.orderflow.order.commands.dto;

public record AddOrderLineRequestDTO(
        String productId,
        int quantity,
        double unitPrice,
        double discount
) {}
