package com.workshopmanager.customer;

import java.time.Instant;

record CustomerResponse(Long id, String firstName, String lastName, String email, String phone,
                       Instant createdAt, Instant updatedAt) {

    static CustomerResponse from(Customer customer) {
        return new CustomerResponse(customer.getId(), customer.getFirstName(), customer.getLastName(),
                customer.getEmail(), customer.getPhone(),
                customer.getCreatedAt(), customer.getUpdatedAt());
    }
}
