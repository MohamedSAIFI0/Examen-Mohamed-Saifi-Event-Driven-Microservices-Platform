package saifi.net.orderflow.order.commands.commands;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.axonframework.modelling.command.TargetAggregateIdentifier;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class CancelOrderCommand {
    @TargetAggregateIdentifier
    private String id;
    private String reason;
}
