package com.workshopmanager.workorder;

import java.math.BigDecimal;
import java.time.Instant;

public record WorkOrderResponse(Long id, Long vehicleId, String description, WorkOrderStatus status,
                                BigDecimal laborCost, BigDecimal totalCost, Instant createdAt,
                                Instant updatedAt, Instant completedAt) {

    public static WorkOrderResponse from(WorkOrder order) {
        return new WorkOrderResponse(order.getId(), order.getVehicle().getId(), order.getDescription(),
                order.getStatus(), order.getLaborCost(), order.getTotalCost(), order.getCreatedAt(),
                order.getUpdatedAt(), order.getCompletedAt());
    }
}
