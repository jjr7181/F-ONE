package com.company.portal.system.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SystemApplicationDecisionRequest(
        @NotBlank @Size(max = 500) String reason) {
}
