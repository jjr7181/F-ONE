package com.company.portal.system.dto;

public record IntegrationTestStepView(
        String code,
        String status,
        String message,
        long responseTimeMs,
        Integer httpStatus) {
}
