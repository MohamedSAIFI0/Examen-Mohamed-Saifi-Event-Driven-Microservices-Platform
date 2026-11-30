package saifi.net.orderflow.order.common.events;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;
import saifi.net.orderflow.order.common.model.OrderLineVO;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class OrderLineAddedEvent {
    private String orderId;
    private OrderLineVO orderLine;
}
