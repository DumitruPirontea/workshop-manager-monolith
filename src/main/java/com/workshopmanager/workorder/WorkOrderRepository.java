package com.workshopmanager.workorder;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface WorkOrderRepository extends JpaRepository<WorkOrder, Long> {

    Page<WorkOrder> findByVehicleIdOrderByCreatedAtDesc(Long vehicleId, Pageable pageable);

    Page<WorkOrder> findByStatus(WorkOrderStatus status, Pageable pageable);

    boolean existsByVehicleId(Long vehicleId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from WorkOrder e where e.id = :id")
    Optional<WorkOrder> lockById(Long id);

    @Query("""
            select w from WorkOrder w where (:vehicleId is null or w.vehicle.id = :vehicleId)
              and (:status is null or w.status = :status)
            """)
    Page<WorkOrder> search(Long vehicleId, WorkOrderStatus status, Pageable pageable);
}
