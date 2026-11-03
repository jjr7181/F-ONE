package com.company.portal.permission.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "메뉴 권한 신청")
public record CreateMenuAuthRequest(
        @NotBlank
        @Size(max = 50)
        @Pattern(regexp = "^[A-Z][A-Z0-9_]*$")
        @Schema(description = "업무 시스템 ID", example = "DISASTER")
        String systemId,

        @NotBlank
        @Size(max = 100)
        @Pattern(regexp = "^[A-Za-z0-9._-]+$")
        @Schema(description = "메뉴 코드", example = "TRAINING_LIST")
        String menuCode,

        @Size(max = 500)
        @Schema(description = "신청 사유", example = "담당 업무 수행을 위해 필요합니다.", nullable = true)
        String requestMessage) {
}
