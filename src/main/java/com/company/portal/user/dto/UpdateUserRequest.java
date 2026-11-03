package com.company.portal.user.dto;

import com.company.portal.user.domain.PortalRole;
import com.company.portal.user.domain.UserStatus;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "관리자 사용자 수정 요청")
public record UpdateUserRequest(
        @Size(min = 1, max = 100)
        @Schema(description = "변경할 사용자 표시명", example = "홍길동", nullable = true)
        String displayName,

        @Email
        @Size(max = 254)
        @Schema(description = "변경할 이메일", example = "user@example.com", nullable = true)
        String email,

        @Schema(description = "변경할 역할", example = "ADMIN", nullable = true)
        PortalRole role,

        @Schema(description = "변경할 계정 상태", example = "ACTIVE", nullable = true)
        UserStatus status) {
}
