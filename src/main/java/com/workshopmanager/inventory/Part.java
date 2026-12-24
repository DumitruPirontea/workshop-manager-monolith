package com.workshopmanager.inventory;

import com.workshopmanager.common.TimestampedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "parts")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Part extends TimestampedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false, unique = true, length = 80)
    private String reference;

    @Column(columnDefinition = "text")
    private String description;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPrice;

    @Column(nullable = false)
    private int stockQuantity;

    @Column(nullable = false)
    private int reservedQuantity;

    @Column(nullable = false)
    private int minimumStock;

    public Part(String name, String reference, String description,
                BigDecimal unitPrice, int stockQuantity, int minimumStock) {
        this.name = name;
        this.reference = reference;
        this.description = description;
        this.unitPrice = unitPrice;
        this.stockQuantity = stockQuantity;
        this.minimumStock = minimumStock;
    }

    void edit(String name, String reference, String description, BigDecimal price, int minimumStock) {
        this.name = name;
        this.reference = reference;
        this.description = description;
        this.unitPrice = price;
        this.minimumStock = minimumStock;
    }

    void restock(int quantity) {
        stockQuantity = Math.addExact(stockQuantity, quantity);
    }

    void settleReservation(int quantity, boolean consume) {
        if (quantity <= 0 || quantity > reservedQuantity) {
            throw new IllegalStateException("Reservation mismatch");
        }
        reservedQuantity -= quantity;
        if (consume) {
            stockQuantity -= quantity;
        }
    }
}
