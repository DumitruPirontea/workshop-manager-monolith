package com.workshopmanager.workorder;

import com.workshopmanager.inventory.InventoryService;
import com.workshopmanager.vehicle.VehicleRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
class WorkOrderService {

    private static final Set<String> SORT_FIELDS = Set.of("id", "status", "laborCost", "totalCost",
            "createdAt", "updatedAt", "completedAt");
    private final WorkOrderRepository orders;
    private final WorkOrderPartRepository lines;
    private final VehicleRepository vehicles;
    private final InventoryService inventory;

    Page<WorkOrderResponse> search(Long vehicleId, WorkOrderStatus status, Pageable pageable) {
        if (pageable.getSort().stream().anyMatch(o -> !SORT_FIELDS.contains(o.getProperty()))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported sort field");
        }
        return orders.search(vehicleId, status, pageable).map(WorkOrderResponse::from);
    }

    WorkOrderDetails get(Long id) {
        var order = orders.findById(id).orElseThrow(WorkOrderService::missing);
        return details(order, lines.findByWorkOrderId(id));
    }

    @Transactional
    WorkOrderDetails create(Long vehicleId, String description, BigDecimal laborCost) {
        var vehicle = vehicles.findById(vehicleId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vehicle not found"));
        var order = new WorkOrder(vehicle, description);
        order.edit(description, laborCost);
        order.recalculate(BigDecimal.ZERO);
        return details(orders.saveAndFlush(order), List.of());
    }

    @Transactional
    WorkOrderDetails update(Long id, String description, BigDecimal laborCost) {
        var order = lockOpen(id);
        order.edit(description, laborCost);
        return recalculate(order);
    }

    @Transactional
    WorkOrderDetails addPart(Long id, Long partId, int quantity) {
        lockOpen(id);
        if (lines.findByWorkOrderIdAndPartId(id, partId).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Part already assigned");
        }
        var part = inventory.reserve(partId, quantity);
        // The atomic stock update clears the persistence context, but the row lock is held until commit.
        var order = orders.findById(id).orElseThrow(WorkOrderService::missing);
        lines.save(new WorkOrderPart(order, part, quantity));
        return recalculate(order);
    }

    @Transactional
    WorkOrderDetails removePart(Long id, Long partId) {
        var order = lockOpen(id);
        var line = lines.findByWorkOrderIdAndPartId(id, partId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Part not assigned"));
        inventory.settle(partId, line.getQuantity(), false);
        lines.delete(line);
        return recalculate(order);
    }

    @Transactional
    WorkOrderDetails changeStatus(Long id, WorkOrderStatus next) {
        var order = lockOpen(id);
        boolean allowed = next == WorkOrderStatus.CANCELLED
                || (order.getStatus() == WorkOrderStatus.PENDING && next == WorkOrderStatus.IN_PROGRESS)
                || (order.getStatus() == WorkOrderStatus.IN_PROGRESS && next == WorkOrderStatus.COMPLETED);
        if (!allowed) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Invalid order transition");
        }
        // All orders lock inventory in ascending part ID order.
        var items = lines.findByWorkOrderId(id);
        if (next != WorkOrderStatus.IN_PROGRESS) {
            for (var item : items) {
                inventory.settle(item.getPart().getId(), item.getQuantity(), next == WorkOrderStatus.COMPLETED);
            }
        }
        order.changeStatus(next);
        orders.flush();
        return details(order, items);
    }

    private WorkOrder lockOpen(Long id) {
        var order = orders.lockById(id).orElseThrow(WorkOrderService::missing);
        if (order.getStatus() == WorkOrderStatus.COMPLETED || order.getStatus() == WorkOrderStatus.CANCELLED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Order is closed");
        }
        return order;
    }

    private WorkOrderDetails recalculate(WorkOrder order) {
        var items = lines.findByWorkOrderId(order.getId());
        var partsCost = items.stream()
                .map(item -> item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (partsCost.add(order.getLaborCost()).compareTo(new BigDecimal("9999999999.99")) > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Order total exceeds limit");
        }
        order.recalculate(partsCost);
        orders.flush();
        return details(order, items);
    }

    private WorkOrderDetails details(WorkOrder order, List<WorkOrderPart> items) {
        return new WorkOrderDetails(WorkOrderResponse.from(order),
                items.stream().map(WorkOrderDetails.Line::from).toList());
    }

    private static ResponseStatusException missing() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Work order not found");
    }
}
