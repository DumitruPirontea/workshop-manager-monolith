package com.workshopmanager.workorder;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkOrderPartRepository extends JpaRepository<WorkOrderPart, Long> {

    List<WorkOrderPart> findByWorkOrderId(Long workOrderId);

    Optional<WorkOrderPart> findByWorkOrderIdAndPartId(Long workOrderId, Long partId);
}
