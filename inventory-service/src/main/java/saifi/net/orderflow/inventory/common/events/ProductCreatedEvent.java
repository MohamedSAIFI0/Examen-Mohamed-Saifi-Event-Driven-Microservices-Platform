package saifi.net.orderflow.inventory.common.events;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;
import saifi.net.orderflow.common.enums.ProductStatus;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class ProductCreatedEvent {
    private String productId;
    private String name;
    private double price;
    private int quantity;
    private ProductStatus status;
    private String categoryId;
}
