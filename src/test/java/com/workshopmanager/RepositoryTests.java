package com.workshopmanager;

import com.workshopmanager.auth.Role;
import com.workshopmanager.auth.User;
import com.workshopmanager.auth.UserRepository;
import com.workshopmanager.customer.Customer;
import com.workshopmanager.customer.CustomerRepository;
import com.workshopmanager.inventory.Part;
import com.workshopmanager.inventory.PartRepository;
import com.workshopmanager.vehicle.FuelType;
import com.workshopmanager.vehicle.Vehicle;
import com.workshopmanager.vehicle.VehicleRepository;
import com.workshopmanager.workorder.WorkOrder;
import com.workshopmanager.workorder.WorkOrderPart;
import com.workshopmanager.workorder.WorkOrderPartRepository;
import com.workshopmanager.workorder.WorkOrderRepository;
import com.workshopmanager.workorder.WorkOrderStatus;
import java.math.BigDecimal;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class RepositoryTests {

    private static final PageRequest FIRST_PAGE = PageRequest.of(0, 10);

    @Autowired private UserRepository users;
    @Autowired private CustomerRepository customers;
    @Autowired private VehicleRepository vehicles;
    @Autowired private WorkOrderRepository orders;
    @Autowired private WorkOrderPartRepository lines;
    @Autowired private PartRepository parts;

    @Test
    @Transactional
    void findsTheUserAndSearchesCustomersByNameEmailOrPhone() {
        users.save(new User("alex", "test-hash", Role.MECHANIC));
        assertThat(users.findByUsername("alex").orElseThrow().getRole()).isEqualTo(Role.MECHANIC);

        var customer = customers.save(new Customer("Alex", "Rivera", "alex@example.org", "555123"));
        customers.save(new Customer("Sam", "Smith", null, null));
        for (String term : new String[]{"alex RIV", "EXAMPLE.org", "5123"}) {
            assertThat(customers.search(term, FIRST_PAGE).getContent()).containsExactly(customer);
        }
    }

    @Test
    @Transactional
    void findsVehicleHistoryAndOrderLines() {
        var customer = customers.save(new Customer("Alex", "Rivera", null, null));
        var vehicle = vehicles.save(new Vehicle(customer, "1234ABC", "Seat", "Leon",
                2020, 45000, FuelType.PETROL));
        var order = orders.save(new WorkOrder(vehicle, "Replace filter"));
        var part = parts.save(new Part("Oil filter", "OF-01", null, BigDecimal.TEN, 3, 1));
        var line = lines.save(new WorkOrderPart(order, part, 1));

        assertThat(vehicles.findByCustomerId(customer.getId(), FIRST_PAGE)).containsExactly(vehicle);
        assertThat(orders.findByVehicleIdOrderByCreatedAtDesc(vehicle.getId(), FIRST_PAGE))
                .containsExactly(order);
        assertThat(orders.findByStatus(WorkOrderStatus.COMPLETED, FIRST_PAGE)).isEmpty();
        assertThat(lines.findByWorkOrderIdAndPartId(order.getId(), part.getId())).contains(line);
    }

    @Test
    @Transactional
    void lowStockUsesAvailableUnitsAndInvalidReservationsChangeNothing() {
        var part = parts.save(new Part("Coolant", "CO-01", null, BigDecimal.TEN, 3, 1));
        assertThat(parts.findLowStock(FIRST_PAGE)).isEmpty();
        assertThat(parts.reserveIfAvailable(part.getId(), 2)).isOne();
        assertThat(parts.reserveIfAvailable(part.getId(), -1)).isZero();
        assertThat(parts.reserveIfAvailable(part.getId(), 0)).isZero();
        assertThat(parts.reserveIfAvailable(part.getId(), 2)).isZero();
        assertThat(parts.findLowStock(FIRST_PAGE)).extracting(Part::getReservedQuantity).containsExactly(2);
    }

    @Test
    void onlyOneConcurrentReservationCanClaimTheLastUnit() throws Exception {
        // Commit the fixture so both worker transactions can see it.
        Long id = parts.save(new Part("Battery", "BAT-01", null, BigDecimal.TEN, 1, 0)).getId();
        try (var workers = Executors.newFixedThreadPool(2)) {
            var start = new CyclicBarrier(2);
            Callable<Integer> reserve = () -> {
                start.await(5, TimeUnit.SECONDS);
                return parts.reserveIfAvailable(id, 1);
            };
            var first = workers.submit(reserve);
            var second = workers.submit(reserve);
            assertThat(new int[]{first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS)})
                    .containsExactlyInAnyOrder(1, 0);
            assertThat(parts.findById(id).orElseThrow().getReservedQuantity()).isOne();
        } finally {
            parts.deleteById(id);
        }
    }
}
