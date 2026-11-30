package saifi.net.orderflow.inventory.common.events;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class ProductStockUpdatedEvent {
    private String productId;
    private int quantityChange;
    private int newTotalQuantity;
}
