package saifi.net.orderflow.inventory.commands.dto;

import saifi.net.orderflow.common.enums.ProductStatus;

public record ChangeStatusRequestDTO(
        ProductStatus status
) {}
