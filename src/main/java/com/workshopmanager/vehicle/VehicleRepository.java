package com.workshopmanager.vehicle;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VehicleRepository extends JpaRepository<Vehicle, Long> {

    Page<Vehicle> findByCustomerId(Long customerId, Pageable pageable);

    boolean existsByCustomerId(Long customerId);

    boolean existsByLicensePlate(String licensePlate);
}
