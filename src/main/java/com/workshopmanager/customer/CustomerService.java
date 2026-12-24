package com.workshopmanager.customer;

import com.workshopmanager.vehicle.VehicleRepository;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class CustomerService {

    private static final Set<String> SORT_FIELDS = Set.of("id", "createdAt", "updatedAt",
            "firstName", "lastName", "email", "phone");

    private final CustomerRepository customers;
    private final VehicleRepository vehicles;

    Page<CustomerResponse> list(String search, Pageable pageable) {
        if (pageable.getSort().stream().anyMatch(order -> !SORT_FIELDS.contains(order.getProperty()))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported sort field");
        }
        return customers.search(search, pageable).map(CustomerResponse::from);
    }

    CustomerResponse get(Long id) {
        return CustomerResponse.from(find(id));
    }

    @Transactional
    CustomerResponse create(CustomerRequest request) {
        var customer = new Customer(request.firstName(), request.lastName(),
                request.email(), request.phone());
        return CustomerResponse.from(customers.saveAndFlush(customer));
    }

    @Transactional
    CustomerResponse update(Long id, CustomerRequest request) {
        var customer = find(id);
        customer.update(request.firstName(), request.lastName(),
                request.email(), request.phone());
        customers.flush();
        return CustomerResponse.from(customer);
    }

    @Transactional
    void delete(Long id) {
        var customer = find(id);
        if (vehicles.existsByCustomerId(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Customer has vehicles");
        }
        customers.delete(customer);
    }

    private Customer find(Long id) {
        return customers.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer not found"));
    }
}
