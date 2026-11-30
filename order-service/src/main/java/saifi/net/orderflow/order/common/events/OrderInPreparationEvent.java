package saifi.net.orderflow.order.common.events;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.time.Instant;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class OrderInPreparationEvent {
    private String orderId;
    private Instant preparationStartedAt;
}
