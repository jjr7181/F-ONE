package com.company.portal.system.dto;

import java.time.Instant;

import com.company.portal.system.domain.SystemEntity;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "하위 업무 시스템 정보")
public record SystemView(
        @Schema(description = "시스템 고유 ID", example = "DISASTER")
        String systemId,
        @Schema(description = "시스템명", example = "장애모의훈련 포탈")
        String systemName,
        @Schema(description = "시스템 설명", example = "장애 모의훈련 업무 시스템", nullable = true)
        String description,
        @Schema(description = "일반 접속 기본 URL", example = "https://disaster.example.com")
        String baseUrl,
        @Schema(description = "임베디드 화면 기본 URL", example = "https://disaster.example.com/embed")
        String embeddedBaseUrl,
        @Schema(description = "하위 시스템 인증 연동 URL", example = "https://disaster.example.com/api/portal/auth")
        String authApiUrl,
        @Schema(description = "사용 여부", example = "true")
        boolean enabled,
        @Schema(description = "SSO(자동 로그인) 사용 여부", example = "true")
        boolean ssoRequired,
        @Schema(description = "등록 일시")
        Instant createdAt,
        @Schema(description = "수정 일시")
        Instant updatedAt) {

    public static SystemView from(SystemEntity system) {
        return new SystemView(
                system.getSystemId(),
                system.getSystemName(),
                system.getDescription(),
                system.getBaseUrl(),
                system.getEmbeddedBaseUrl(),
                system.getAuthApiUrl(),
                system.isEnabled(),
                system.isSsoRequired(),
                system.getCreatedAt(),
                system.getUpdatedAt());
    }
}
