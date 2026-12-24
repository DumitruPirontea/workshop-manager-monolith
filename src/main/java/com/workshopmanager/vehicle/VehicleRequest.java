package com.workshopmanager.vehicle;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.util.Locale;

record VehicleRequest(
        @NotNull @Positive Long customerId,
        @NotBlank @Size(max = 20) String licensePlate,
        @NotBlank @Size(max = 80) String brand,
        @NotBlank @Size(max = 100) String model,
        @NotNull @Min(1886) @Max(9999) Integer year,
        @NotNull @PositiveOrZero Integer mileage,
        @NotNull FuelType fuelType) {
    VehicleRequest {
        if (licensePlate != null) {
            licensePlate = licensePlate.strip().toUpperCase(Locale.ROOT);
        }
    }
}
