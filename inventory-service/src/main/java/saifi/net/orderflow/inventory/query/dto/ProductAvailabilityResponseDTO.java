package saifi.net.orderflow.inventory.query.dto;

import saifi.net.orderflow.common.enums.ProductStatus;

public record ProductAvailabilityResponseDTO(
        String productId,
        boolean available,
        int currentStock,
        ProductStatus status,
        String message
) {}
