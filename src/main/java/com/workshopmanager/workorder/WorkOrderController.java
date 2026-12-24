package com.workshopmanager.workorder;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PagedModel;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/work-orders")
@RequiredArgsConstructor
class WorkOrderController {

    private final WorkOrderService service;

    @GetMapping
    PagedModel<WorkOrderResponse> list(@RequestParam(required = false) Long vehicleId,
            @RequestParam(required = false) WorkOrderStatus status,
            @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {
        return new PagedModel<>(service.search(vehicleId, status, pageable));
    }

    @GetMapping("/{id}")
    WorkOrderDetails get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    ResponseEntity<WorkOrderDetails> create(@Valid @RequestBody Create input) {
        var result = service.create(input.vehicleId(), input.description(), input.laborCost());
        return ResponseEntity.created(URI.create("/api/work-orders/" + result.order().id())).body(result);
    }

    @PutMapping("/{id}")
    WorkOrderDetails update(@PathVariable Long id, @Valid @RequestBody Edit input) {
        return service.update(id, input.description(), input.laborCost());
    }

    @PatchMapping("/{id}/status")
    WorkOrderDetails status(@PathVariable Long id, @Valid @RequestBody Transition input) {
        return service.changeStatus(id, input.status());
    }

    @PostMapping("/{id}/parts")
    WorkOrderDetails addPart(@PathVariable Long id, @Valid @RequestBody Assignment input) {
        return service.addPart(id, input.partId(), input.quantity());
    }

    @DeleteMapping("/{id}/parts/{partId}")
    WorkOrderDetails removePart(@PathVariable Long id, @PathVariable Long partId) {
        return service.removePart(id, partId);
    }

    record Create(@NotNull @Positive Long vehicleId, @NotBlank String description,
                  @NotNull @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal laborCost) {}
    record Edit(@NotBlank String description,
                @NotNull @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal laborCost) {}
    record Transition(@NotNull WorkOrderStatus status) {}
    record Assignment(@NotNull @Positive Long partId, @Positive int quantity) {}
}
