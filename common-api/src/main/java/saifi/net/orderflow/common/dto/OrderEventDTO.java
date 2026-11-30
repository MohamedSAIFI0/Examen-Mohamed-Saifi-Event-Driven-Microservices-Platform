package saifi.net.orderflow.common.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;
import saifi.net.orderflow.common.enums.OrderStatus;

import java.time.Instant;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class OrderEventDTO {
    private String orderId;
    private String customerId;
    private OrderStatus status;
    private double totalAmount;
    private int itemCount;
    private Instant timestamp;
}
