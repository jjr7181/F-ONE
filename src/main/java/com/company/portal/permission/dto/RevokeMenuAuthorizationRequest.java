package com.company.portal.permission.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "관리자 권한 회수 사유")
public record RevokeMenuAuthorizationRequest(
        @NotBlank
        @Size(max = 500)
        @Schema(description = "권한 회수 사유", example = "담당 업무 변경")
        String reason) {
}
