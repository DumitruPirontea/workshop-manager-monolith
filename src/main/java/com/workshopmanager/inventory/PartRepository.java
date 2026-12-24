package com.workshopmanager.inventory;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

public interface PartRepository extends JpaRepository<Part, Long> {

    @Query("select p from Part p where p.stockQuantity - p.reservedQuantity <= p.minimumStock")
    Page<Part> findLowStock(Pageable pageable);

    // Check availability and reserve in a single write. Zero rows means nothing was reserved.
    @Transactional
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            update parts
            set reserved_quantity = reserved_quantity + :quantity, updated_at = current_timestamp
            where id = :partId and :quantity > 0
              and stock_quantity - reserved_quantity >= :quantity
            """, nativeQuery = true)
    int reserveIfAvailable(Long partId, int quantity);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Part e where e.id = :id")
    Optional<Part> lockById(Long id);

    @Query("""
            select p from Part p
            where (:lowStock = false or p.stockQuantity - p.reservedQuantity <= p.minimumStock)
              and (lower(p.name) like lower(concat('%', :search, '%'))
                or lower(p.reference) like lower(concat('%', :search, '%')))
            """)
    Page<Part> search(String search, boolean lowStock, Pageable pageable);
}
