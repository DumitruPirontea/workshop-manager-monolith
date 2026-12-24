package com.workshopmanager.workorder;

import java.util.List;
import org.springframework.data.jpa.repository.Query;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkOrderPartRepository extends JpaRepository<WorkOrderPart, Long> {

    @Query("select l from WorkOrderPart l where l.workOrder.id = :workOrderId order by l.part.id")
    List<WorkOrderPart> findByWorkOrderId(Long workOrderId);

    Optional<WorkOrderPart> findByWorkOrderIdAndPartId(Long workOrderId, Long partId);
}
