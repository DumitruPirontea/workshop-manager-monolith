package com.workshopmanager.inventory;

import java.math.BigDecimal;

record PartResponse(Long id, String name, String reference, String description,
                    BigDecimal unitPrice, int stockQuantity, int reservedQuantity,
                    int availableQuantity, int minimumStock, boolean lowStock) {

    static PartResponse from(Part part) {
        int available = part.getStockQuantity() - part.getReservedQuantity();
        return new PartResponse(part.getId(), part.getName(), part.getReference(), part.getDescription(),
                part.getUnitPrice(), part.getStockQuantity(), part.getReservedQuantity(),
                available, part.getMinimumStock(), available <= part.getMinimumStock());
    }
}
