package com.company.portal.system.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "업무 시스템 등록 요청")
public record CreateSystemRequest(
        @NotBlank
        @Size(min = 2, max = 50)
        @Pattern(regexp = "^[A-Z][A-Z0-9_]*$")
        @Schema(description = "시스템 고유 ID", example = "DISASTER")
        String systemId,

        @NotBlank
        @Size(max = 100)
        @Schema(description = "시스템명", example = "장애모의훈련 포탈")
        String systemName,

        @Size(max = 2000)
        @Schema(description = "시스템 설명", example = "장애 모의훈련 업무 시스템", nullable = true)
        String description,

        @NotBlank
        @Size(max = 2048)
        @Schema(description = "일반 접속 기본 URL", example = "https://disaster.example.com")
        String baseUrl,

        @NotBlank
        @Size(max = 2048)
        @Schema(description = "임베디드 화면 기본 URL", example = "https://disaster.example.com/embed")
        String embeddedBaseUrl,

        @Schema(description = "사용 여부 (미입력 시 true)", example = "true", nullable = true)
        Boolean enabled,

        @Schema(description = "SSO(자동 로그인) 사용 여부 (미입력 시 true)", example = "true", nullable = true)
        Boolean ssoRequired,

        @Schema(description = "외부 메뉴 API 경로 (SSO 사용 시스템에서만 사용, 미입력 가능)",
                example = "/api/portal/menus", nullable = true)
        String menuApiPath) {
}
