package saifi.net.orderflow.order.commands.commands;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.axonframework.modelling.command.TargetAggregateIdentifier;
import saifi.net.orderflow.order.common.model.OrderLineVO;

import java.time.Instant;
import java.util.List;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class CreateOrderCommand {
    @TargetAggregateIdentifier
    private String id;
    private String customerId;
    private Instant deliveryDate;
    private String deliveryAddress;
    private List<OrderLineVO> orderLines;
}
