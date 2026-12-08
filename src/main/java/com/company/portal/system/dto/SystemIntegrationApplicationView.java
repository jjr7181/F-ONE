package com.company.portal.system.dto;

import java.time.Instant;
import java.util.UUID;

import com.company.portal.system.domain.SystemIntegrationApplicationEntity;

public record SystemIntegrationApplicationView(
        UUID applicationId,
        UUID applicantUserId,
        String applicantLoginId,
        String systemId,
        String systemName,
        String description,
        String baseUrl,
        String embeddedBaseUrl,
        String menuApiPath,
        boolean ssoRequired,
        String requestMessage,
        String status,
        Instant submittedAt,
        Instant decidedAt,
        UUID decidedBy,
        String decisionReason,
        String menuSyncStatus,
        UUID menuSyncRunId,
        String menuSyncError) {

    public static SystemIntegrationApplicationView from(
            SystemIntegrationApplicationEntity application,
            String applicantLoginId) {
        return new SystemIntegrationApplicationView(
                application.getApplicationId(),
                application.getApplicantUserId(),
                applicantLoginId,
                application.getSystemId(),
                application.getSystemName(),
                application.getDescription(),
                application.getBaseUrl(),
                application.getEmbeddedBaseUrl(),
                application.getMenuApiPath(),
                application.getSsoRequired(),
                application.getRequestMessage(),
                application.getStatus().name(),
                application.getSubmittedAt(),
                application.getDecidedAt(),
                application.getDecidedBy(),
                application.getDecisionReason(),
                application.getMenuSyncStatus(),
                application.getMenuSyncRunId(),
                application.getMenuSyncError());
    }
}
