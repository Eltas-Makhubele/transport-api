package com.makhubele.transportapi.school;

import jakarta.validation.constraints.NotBlank;

public record SchoolRequest(
        @NotBlank String name,
        String address,
        String contactPerson,
        String contactPhone
) {}