package com.company.portal.system.dto;

import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SubmitSystemIntegrationApplicationRequest(
        @NotNull UUID testId,
        @NotNull @Valid SystemIntegrationConfigRequest config,
        @NotNull Boolean ssoRequired,
        @Size(max = 500) String requestMessage) {
}
