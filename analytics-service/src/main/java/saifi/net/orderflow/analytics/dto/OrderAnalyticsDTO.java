package saifi.net.orderflow.analytics.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import saifi.net.orderflow.common.dto.OrderEventDTO;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
public class OrderAnalyticsDTO {
    private Instant windowStart;
    private Instant windowEnd;
    private long orderCount;
    private double totalAmount;
    private double averageAmount;

    public OrderAnalyticsDTO aggregate(OrderEventDTO order) {
        if (order == null) {
            return this;
        }
        long newCount = this.orderCount + 1;
        double newTotal = this.totalAmount + order.getTotalAmount();
        double newAverage = newCount > 0 ? (newTotal / newCount) : 0.0;
        return this.toBuilder()
                .orderCount(newCount)
                .totalAmount(Math.round(newTotal * 100.0) / 100.0)
                .averageAmount(Math.round(newAverage * 100.0) / 100.0)
                .build();
    }
}
