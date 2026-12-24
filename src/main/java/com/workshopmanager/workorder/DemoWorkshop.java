package com.workshopmanager.workorder;

import com.workshopmanager.customer.Customer;
import com.workshopmanager.customer.CustomerRepository;
import com.workshopmanager.inventory.Part;
import com.workshopmanager.inventory.PartRepository;
import com.workshopmanager.vehicle.FuelType;
import com.workshopmanager.vehicle.Vehicle;
import com.workshopmanager.vehicle.VehicleRepository;
import java.math.BigDecimal;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("demo")
@RequiredArgsConstructor
class DemoWorkshop implements CommandLineRunner {

    private final CustomerRepository customers;
    private final VehicleRepository vehicles;
    private final PartRepository parts;
    private final WorkOrderService orders;

    @Override
    @Transactional
    public void run(String... args) {
        if (customers.count() != 0 || parts.count() != 0) {
            return;
        }
        var alex = customers.save(new Customer("Alex", "Rivera", "alex@example.org", null));
        var sara = customers.save(new Customer("Sara", "Vega", "sara@example.org", null));
        var car = vehicles.save(new Vehicle(alex, "DEMO-01", "Seat", "Leon", 2020, 62000, FuelType.PETROL));
        var van = vehicles.save(new Vehicle(sara, "DEMO-02", "Ford", "Transit", 2019, 87000, FuelType.DIESEL));
        var filter = parts.save(new Part("Oil filter", "OIL-01", null, new BigDecimal("12.50"), 8, 2));
        var pads = parts.save(new Part("Brake pads", "BRK-01", null, new BigDecimal("45.00"), 3, 2));
        parts.save(new Part("Battery", "BAT-01", null, new BigDecimal("99.90"), 1, 1));
        var done = orders.create(car.getId(), "Oil filter replacement", new BigDecimal("35.00")).order();
        orders.addPart(done.id(), filter.getId(), 1);
        orders.changeStatus(done.id(), WorkOrderStatus.IN_PROGRESS);
        orders.changeStatus(done.id(), WorkOrderStatus.COMPLETED);
        var active = orders.create(van.getId(), "Front brake service", new BigDecimal("60.00")).order();
        orders.addPart(active.id(), pads.getId(), 1);
        orders.changeStatus(active.id(), WorkOrderStatus.IN_PROGRESS);
        orders.create(car.getId(), "Check battery", new BigDecimal("15.00"));
    }
}
