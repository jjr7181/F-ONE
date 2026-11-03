package com.company.portal.system.dto;

import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "업무 시스템 수정 요청")
public record UpdateSystemRequest(
        @Size(min = 1, max = 100)
        @Schema(description = "변경할 시스템명", example = "장애모의훈련 포탈", nullable = true)
        String systemName,

        @Size(max = 2000)
        @Schema(description = "변경할 시스템 설명", nullable = true)
        String description,

        @Size(max = 2048)
        @Schema(description = "변경할 일반 접속 기본 URL", nullable = true)
        String baseUrl,

        @Size(max = 2048)
        @Schema(description = "변경할 임베디드 화면 기본 URL", nullable = true)
        String embeddedBaseUrl,

        @Size(max = 2048)
        @Schema(description = "변경할 인증 연동 URL", nullable = true)
        String authApiUrl,

        @Schema(description = "시스템 사용 여부 변경", example = "false", nullable = true)
        Boolean enabled) {
}
