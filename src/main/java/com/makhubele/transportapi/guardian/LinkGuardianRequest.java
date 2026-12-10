package com.makhubele.transportapi.guardian;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record LinkGuardianRequest(
        @NotBlank @Email String email,
        String relationship,
        Boolean authorizedToCollect,
        Boolean primaryContact
) {}