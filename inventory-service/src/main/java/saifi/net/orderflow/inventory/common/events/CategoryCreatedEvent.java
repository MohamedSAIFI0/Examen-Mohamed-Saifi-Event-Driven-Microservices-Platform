package saifi.net.orderflow.inventory.common.events;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class CategoryCreatedEvent {
    private String categoryId;
    private String name;
    private String description;
}
