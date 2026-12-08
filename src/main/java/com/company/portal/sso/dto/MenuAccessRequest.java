package com.company.portal.sso.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "시스템 메뉴 접근 권한 재검증 요청")
public record MenuAccessRequest(
        @NotBlank
        @Size(min = 2, max = 50)
        @Pattern(regexp = "^[A-Z][A-Z0-9_]*$")
        @Schema(description = "업무 시스템 ID", example = "DISASTER")
        String systemId,

        @NotBlank
        @Size(max = 100)
        @Pattern(regexp = "^[A-Za-z0-9._-]+$")
        @Schema(description = "승인된 메뉴 코드", example = "TRAINING_LIST")
        String menuCode) {
}
