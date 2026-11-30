package saifi.net.orderflow.inventory.query.entities;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import saifi.net.orderflow.common.enums.ProductStatus;

import java.time.Instant;

@Entity
@Table(name = "products")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class Product {

    @Id
    private String id;
    private String name;
    private double price;
    private int quantity;

    @Enumerated(EnumType.STRING)
    private ProductStatus status;

    private String categoryId;

    @ManyToOne
    @JoinColumn(name = "category_fk", insertable = false, updatable = false)
    private Category category;

    private Instant createdAt;
    private Instant updatedAt;
}
