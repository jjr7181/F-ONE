package com.company.portal.system.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

@Schema(description = "시스템 연동 사전 테스트 요청")
public record SystemIntegrationTestRequest(
        @Valid @NotNull SystemIntegrationConfigRequest config,

        @Schema(description = "SSO(자동 로그인) 사용 여부 (미입력 시 true). false이면 메뉴 API 및 외부 로그인 검증을 생략하고 "
                + "URL 형식 및 iframe URL 검증만 수행합니다.", example = "true", nullable = true)
        Boolean ssoRequired) {

    public boolean resolvedSsoRequired() {
        return ssoRequired == null || ssoRequired;
    }
}
