package saifi.net.orderflow.order.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Map;

@FeignClient(name = "inventory-service")
public interface InventoryRestClient {

    @GetMapping("/api/inventory/products/{productId}")
    Map<String, Object> getProductById(@PathVariable("productId") String productId);

    @GetMapping("/api/inventory/products/{productId}/availability")
    Map<String, Object> checkAvailability(@PathVariable("productId") String productId,
                                          @RequestParam("quantity") int quantity);

    @PostMapping("/api/inventory/products/commands/{productId}/stock")
    String updateStock(@PathVariable("productId") String productId,
                       @RequestBody Map<String, Object> request);
}
