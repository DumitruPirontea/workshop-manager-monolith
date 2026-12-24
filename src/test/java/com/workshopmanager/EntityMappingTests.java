package com.workshopmanager;

import com.workshopmanager.auth.Role;
import com.workshopmanager.auth.User;
import com.workshopmanager.customer.Customer;
import com.workshopmanager.inventory.Part;
import com.workshopmanager.vehicle.FuelType;
import com.workshopmanager.vehicle.Vehicle;
import com.workshopmanager.workorder.WorkOrder;
import com.workshopmanager.workorder.WorkOrderPart;
import com.workshopmanager.workorder.WorkOrderStatus;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class EntityMappingTests {

    @PersistenceContext
    private EntityManager entityManager;

    @Test
    void persistsUserRoleAsText() {
        var user = new User("alex", "test-hash", Role.MECHANIC);
        entityManager.persist(user);
        entityManager.flush();
        entityManager.clear();

        assertThat(entityManager.find(User.class, user.getId()).getRole()).isEqualTo(Role.MECHANIC);
    }

    @Test
    void loadsRepairDetailsAndKeepsTheOriginalPartPrice() {
        var customer = new Customer("Alex", "Rivera", null, null);
        var vehicle = new Vehicle(customer, "1234ABC", "Seat", "Leon", 2020, 45000, FuelType.PETROL);
        var order = new WorkOrder(vehicle, "Replace oil filter");
        var part = new Part("Oil filter", "OF-01", null, new BigDecimal("12.50"), 3, 1);
        entityManager.persist(customer);
        entityManager.persist(vehicle);
        entityManager.persist(order);
        entityManager.persist(part);

        var line = new WorkOrderPart(order, part, 1);
        entityManager.persist(line);
        entityManager.flush();
        entityManager.createQuery("update Part p set p.unitPrice = :price where p.id = :id")
                .setParameter("price", new BigDecimal("15.00"))
                .setParameter("id", part.getId())
                .executeUpdate();
        entityManager.clear();

        var saved = entityManager.find(WorkOrderPart.class, line.getId());
        var savedOrder = saved.getWorkOrder();
        assertThat(saved.getUnitPrice()).isEqualByComparingTo("12.50");
        assertThat(saved.getPart().getUnitPrice()).isEqualByComparingTo("15.00");
        assertThat(savedOrder.getStatus()).isEqualTo(WorkOrderStatus.PENDING);
        assertThat(savedOrder.getCreatedAt()).isNotNull();
        assertThat(savedOrder.getVehicle().getFuelType()).isEqualTo(FuelType.PETROL);
        assertThat(savedOrder.getVehicle().getCustomer().getFirstName()).isEqualTo("Alex");
    }
}
