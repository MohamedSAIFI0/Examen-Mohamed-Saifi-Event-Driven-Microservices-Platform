package saifi.net.orderflow.order.common.events;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;
import saifi.net.orderflow.common.enums.OrderStatus;
import saifi.net.orderflow.order.common.model.OrderLineVO;

import java.time.Instant;
import java.util.List;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class OrderCreatedEvent {
    private String orderId;
    private String customerId;
    private Instant orderDate;
    private Instant deliveryDate;
    private String deliveryAddress;
    private OrderStatus status;
    private List<OrderLineVO> orderLines;
}
