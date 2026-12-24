package com.workshopmanager.workorder;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import java.math.BigDecimal;
import java.util.List;

record WorkOrderDetails(@JsonUnwrapped WorkOrderResponse order, List<Line> parts) {

    record Line(Long partId, int quantity, BigDecimal unitPrice) {
        static Line from(WorkOrderPart line) {
            return new Line(line.getPart().getId(), line.getQuantity(), line.getUnitPrice());
        }
    }
}
