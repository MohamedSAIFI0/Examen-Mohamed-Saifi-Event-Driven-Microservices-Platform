package saifi.net.orderflow.customer.commands.commands;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.axonframework.modelling.command.TargetAggregateIdentifier;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class DeactivateCustomerCommand {
    @TargetAggregateIdentifier
    private String id;
}
