package com.makhubele.transportapi.student;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record StudentRequest(
        @NotNull Long schoolId,
        @NotBlank String firstName,
        @NotBlank String lastName,
        @NotNull Level level,
        @NotBlank String pickupAddress,
        @NotBlank String dropoffAddress,
        String notes
) {}