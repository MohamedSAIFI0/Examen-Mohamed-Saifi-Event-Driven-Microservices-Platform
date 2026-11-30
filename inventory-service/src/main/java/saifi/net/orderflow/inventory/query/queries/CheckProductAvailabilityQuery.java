package saifi.net.orderflow.inventory.query.queries;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class CheckProductAvailabilityQuery {
    private String productId;
    private int requestedQuantity;
}
