package com.company.portal.system.dto;

import com.company.portal.system.domain.SystemEntity;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "로그인 사용자가 접근 가능한 업무 시스템")
public record MySystemView(
        @Schema(description = "시스템 고유 ID")
        String systemId,
        @Schema(description = "시스템명")
        String systemName,
        @Schema(description = "일반 접속 기본 URL")
        String baseUrl,
        @Schema(description = "임베디드 화면 기본 URL")
        String embeddedBaseUrl,
        @Schema(description = "SSO(자동 로그인) 사용 여부")
        boolean ssoRequired) {

    public static MySystemView from(SystemEntity system) {
        return new MySystemView(
                system.getSystemId(),
                system.getSystemName(),
                system.getBaseUrl(),
                system.getEmbeddedBaseUrl(),
                system.isSsoRequired());
    }
}
