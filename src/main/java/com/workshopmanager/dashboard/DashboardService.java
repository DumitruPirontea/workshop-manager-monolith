package com.workshopmanager.dashboard;

import com.workshopmanager.workorder.WorkOrderRepository;
import com.workshopmanager.workorder.WorkOrderResponse;
import java.math.BigDecimal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
class DashboardService {

    private final JdbcClient jdbc;
    private final WorkOrderRepository orders;

    @Transactional(readOnly = true)
    Summary summary() {
        var latest = orders.findAll(PageRequest.of(0, 5, Sort.by("id").descending()))
                .map(WorkOrderResponse::from).getContent();
        return jdbc.sql("""
                select (select count(*) from customers) as customers,
                       (select count(*) from vehicles) as vehicles,
                       (select count(*) from parts where stock_quantity - reserved_quantity <= minimum_stock) as low,
                       count(*) filter (where status = 'PENDING') as pending,
                       count(*) filter (where status = 'IN_PROGRESS') as ongoing,
                       count(*) filter (where status = 'COMPLETED') as completed,
                       coalesce(sum(total_cost) filter (where status = 'COMPLETED'), 0) as revenue
                from work_orders
                """).query((rs, row) -> new Summary(rs.getLong("customers"), rs.getLong("vehicles"),
                        rs.getLong("pending"), rs.getLong("ongoing"), rs.getLong("completed"),
                        rs.getBigDecimal("revenue"), rs.getLong("low"), latest)).single();
    }

    record Summary(long customers, long vehicles, long pendingOrders, long inProgressOrders,
                   long completedOrders, BigDecimal revenue, long lowStockParts,
                   List<WorkOrderResponse> latestOrders) {}
}
