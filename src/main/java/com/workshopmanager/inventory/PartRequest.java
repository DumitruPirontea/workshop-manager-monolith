package com.workshopmanager.inventory;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

record PartRequest(@NotBlank @Size(max = 150) String name,
                   @NotBlank @Size(max = 80) String reference,
                   String description,
                   @NotNull @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal unitPrice,
                   @PositiveOrZero Integer stockQuantity,
                   @NotNull @PositiveOrZero Integer minimumStock) {}
