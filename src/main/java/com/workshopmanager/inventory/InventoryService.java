package com.workshopmanager.inventory;

import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InventoryService {

    private static final Set<String> SORT_FIELDS = Set.of("id", "name", "reference", "unitPrice",
            "stockQuantity", "reservedQuantity", "minimumStock", "createdAt", "updatedAt");
    private final PartRepository parts;

    Page<PartResponse> search(String search, boolean lowStock, Pageable pageable) {
        if (pageable.getSort().stream().anyMatch(o -> !SORT_FIELDS.contains(o.getProperty()))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported sort field");
        }
        return parts.search(search.strip(), lowStock, pageable).map(PartResponse::from);
    }

    PartResponse get(Long id) {
        return PartResponse.from(find(id));
    }

    @Transactional
    PartResponse create(PartRequest input) {
        var part = new Part(input.name(), input.reference(), input.description(), input.unitPrice(),
                input.stockQuantity() == null ? 0 : input.stockQuantity(), input.minimumStock());
        return PartResponse.from(parts.save(part));
    }

    @Transactional
    PartResponse update(Long id, PartRequest input) {
        var part = lock(id);
        if (input.stockQuantity() != null && input.stockQuantity() != part.getStockQuantity()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Use the stock endpoint to add units");
        }
        part.edit(input.name(), input.reference(), input.description(), input.unitPrice(), input.minimumStock());
        return PartResponse.from(part);
    }

    @Transactional
    PartResponse restock(Long id, int quantity) {
        var part = lock(id);
        if (quantity > Integer.MAX_VALUE - part.getStockQuantity()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Stock limit exceeded");
        }
        part.restock(quantity);
        return PartResponse.from(part);
    }

    @Transactional
    void delete(Long id) {
        parts.delete(lock(id));
    }

    @Transactional
    public Part reserve(Long id, int quantity) {
        if (parts.reserveIfAvailable(id, quantity) == 0) {
            find(id);
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Insufficient available stock");
        }
        return find(id);
    }

    @Transactional
    public void settle(Long id, int quantity, boolean consume) {
        lock(id).settleReservation(quantity, consume);
    }

    private Part find(Long id) {
        return parts.findById(id).orElseThrow(InventoryService::missing);
    }

    private Part lock(Long id) {
        return parts.lockById(id).orElseThrow(InventoryService::missing);
    }

    private static ResponseStatusException missing() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Part not found");
    }
}
