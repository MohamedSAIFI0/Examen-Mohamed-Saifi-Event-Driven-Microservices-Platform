package saifi.net.orderflow.customer.common.events;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class CustomerCreatedEvent {
    private String customerId;
    private String name;
    private String address;
    private String email;
    private String phone;
}
