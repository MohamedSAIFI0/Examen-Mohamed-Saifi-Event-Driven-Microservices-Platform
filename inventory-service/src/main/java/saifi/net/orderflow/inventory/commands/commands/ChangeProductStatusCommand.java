package saifi.net.orderflow.inventory.commands.commands;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.axonframework.modelling.command.TargetAggregateIdentifier;
import saifi.net.orderflow.common.enums.ProductStatus;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class ChangeProductStatusCommand {
    @TargetAggregateIdentifier
    private String id;
    private ProductStatus newStatus;
}
