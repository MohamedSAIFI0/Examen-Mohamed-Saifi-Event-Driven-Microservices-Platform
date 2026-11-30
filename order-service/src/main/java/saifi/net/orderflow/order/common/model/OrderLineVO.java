package saifi.net.orderflow.order.common.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class OrderLineVO {
    private String orderLineId;
    private String productId;
    private int quantity;
    private double unitPrice;
    private double discount; // 0.0 to 1.0 (e.g., 0.1 for 10%)
}
