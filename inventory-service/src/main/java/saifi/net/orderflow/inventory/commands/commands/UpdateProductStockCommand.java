package saifi.net.orderflow.inventory.commands.commands;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.axonframework.modelling.command.TargetAggregateIdentifier;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class UpdateProductStockCommand {
    @TargetAggregateIdentifier
    private String id;
    private int quantityChange; // Positive to add stock, negative to reserve/decrement
}
