package com.makhubele.transportapi.fleet;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

import java.time.LocalDate;

public record VehicleRequest(
        @NotBlank String plate,
        String model,
        @Min(1) int capacity,
        LocalDate licenseExpiry,
        LocalDate serviceDueDate
) {}