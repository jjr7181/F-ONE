package com.company.portal.system.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record SystemIntegrationTestView(
        boolean success,
        UUID testId,
        Instant expiresAt,
        List<IntegrationTestStepView> steps) {
}
