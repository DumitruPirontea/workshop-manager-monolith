package com.workshopmanager.vehicle;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface VehicleRepository extends JpaRepository<Vehicle, Long> {

    Page<Vehicle> findByCustomerId(Long customerId, Pageable pageable);

    boolean existsByCustomerId(Long customerId);

    boolean existsByLicensePlate(String licensePlate);

    @Query("""
            select v from Vehicle v
            where (:customerId is null or v.customer.id = :customerId)
              and (lower(v.licensePlate) like lower(concat('%', :term, '%'))
                or lower(v.brand) like lower(concat('%', :term, '%'))
                or lower(v.model) like lower(concat('%', :term, '%')))
            """)
    Page<Vehicle> search(String term, Long customerId, Pageable pageable);
}
