package saifi.net.orderflow.inventory.commands.commands;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.axonframework.modelling.command.TargetAggregateIdentifier;
import saifi.net.orderflow.common.enums.ProductStatus;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class CreateProductCommand {
    @TargetAggregateIdentifier
    private String id;
    private String name;
    private double price;
    private int quantity;
    private ProductStatus status;
    private String categoryId;
}
