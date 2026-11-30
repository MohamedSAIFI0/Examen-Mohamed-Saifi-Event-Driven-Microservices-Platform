package saifi.net.orderflow.order.commands.dto;

import java.time.Instant;
import java.util.List;

public record CreateOrderRequestDTO(
        String customerId,
        Instant deliveryDate,
        String deliveryAddress,
        List<OrderLineRequestDTO> orderLines
) {
    public record OrderLineRequestDTO(
            String productId,
            int quantity,
            double unitPrice,
            double discount
    ) {}
}
