package com.company.portal.system.dto;

import java.time.Instant;

import com.company.portal.system.domain.SystemIntegrationCredentialEntity;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "하위 시스템 서버 간 인증 설정 (비밀키 미포함)")
public record SystemIntegrationCredentialView(
        @Schema(description = "업무 시스템 ID", example = "DISASTER")
        String systemId,
        @Schema(description = "API Key 식별자", example = "portal-sync-prod")
        String apiKeyId,
        @Schema(description = "HMAC 비밀키 설정 여부", example = "true")
        boolean secretConfigured,
        @Schema(description = "수정 일시")
        Instant updatedAt) {

    public static SystemIntegrationCredentialView from(SystemIntegrationCredentialEntity credential) {
        return new SystemIntegrationCredentialView(
                credential.getSystemId(),
                credential.getApiKeyId(),
                true,
                credential.getUpdatedAt());
    }
}
