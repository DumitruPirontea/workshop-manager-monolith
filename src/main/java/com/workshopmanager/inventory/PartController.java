package com.workshopmanager.inventory;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/parts")
@RequiredArgsConstructor
class PartController {

    private final InventoryService inventory;

    @GetMapping
    PagedModel<PartResponse> list(@RequestParam(defaultValue = "") String search,
                                  @RequestParam(defaultValue = "false") boolean lowStock,
                                  @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return new PagedModel<>(inventory.search(search, lowStock, pageable));
    }

    @GetMapping("/{id}")
    PartResponse get(@PathVariable Long id) {
        return inventory.get(id);
    }

    @PostMapping
    ResponseEntity<PartResponse> create(@Valid @RequestBody PartRequest input) {
        var part = inventory.create(input);
        return ResponseEntity.created(URI.create("/api/parts/" + part.id())).body(part);
    }

    @PutMapping("/{id}")
    PartResponse update(@PathVariable Long id, @Valid @RequestBody PartRequest input) {
        return inventory.update(id, input);
    }

    @PatchMapping("/{id}/stock")
    PartResponse restock(@PathVariable Long id, @Valid @RequestBody Restock input) {
        return inventory.restock(id, input.quantity());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable Long id) {
        inventory.delete(id);
    }

    record Restock(@Positive int quantity) {}
}
