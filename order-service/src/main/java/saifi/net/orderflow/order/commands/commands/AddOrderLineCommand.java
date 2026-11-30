package saifi.net.orderflow.order.commands.commands;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.axonframework.modelling.command.TargetAggregateIdentifier;
import saifi.net.orderflow.order.common.model.OrderLineVO;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class AddOrderLineCommand {
    @TargetAggregateIdentifier
    private String id;
    private OrderLineVO orderLine;
}
