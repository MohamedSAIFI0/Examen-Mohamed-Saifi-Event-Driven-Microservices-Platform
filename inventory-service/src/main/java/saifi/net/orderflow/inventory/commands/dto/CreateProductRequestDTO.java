package saifi.net.orderflow.inventory.commands.dto;

import saifi.net.orderflow.common.enums.ProductStatus;

public record CreateProductRequestDTO(
        String name,
        double price,
        int quantity,
        ProductStatus status,
        String categoryId
) {}
