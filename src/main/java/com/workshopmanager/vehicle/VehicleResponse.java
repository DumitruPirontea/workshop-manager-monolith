package com.workshopmanager.vehicle;

import java.time.Instant;

record VehicleResponse(Long id, Long customerId, String licensePlate, String brand, String model,
                       int year, int mileage, FuelType fuelType,
                       Instant createdAt, Instant updatedAt) {

    static VehicleResponse from(Vehicle vehicle) {
        return new VehicleResponse(vehicle.getId(), vehicle.getCustomer().getId(), vehicle.getLicensePlate(),
                vehicle.getBrand(), vehicle.getModel(), vehicle.getYear(), vehicle.getMileage(),
                vehicle.getFuelType(),
                vehicle.getCreatedAt(), vehicle.getUpdatedAt());
    }
}
