package saifi.net.orderflow.order.query.queries;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class GetOrdersByCustomerQuery {
    private String customerId;
}
