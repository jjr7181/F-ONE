package com.company.portal.user.dto;

import com.company.portal.user.domain.PortalRole;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "관리자 사용자 등록 요청")
public record CreateUserRequest(
        @NotBlank
        @Size(min = 3, max = 100)
        @Pattern(regexp = "^[A-Za-z0-9._-]+$")
        @Schema(description = "로그인 ID (영문, 숫자, 점, 밑줄, 하이픈)", example = "employee001")
        String loginId,

        @NotBlank
        @Size(max = 100)
        @Schema(description = "사용자 표시명", example = "홍길동")
        String displayName,

        @Email
        @Size(max = 254)
        @Schema(description = "이메일", example = "user@example.com", nullable = true)
        String email,

        @NotBlank
        @Size(min = 12, max = 64)
        @Schema(description = "최초 비밀번호 (12자 이상)", example = "StrongPassphrase1!", accessMode = Schema.AccessMode.WRITE_ONLY)
        String initialPassword,

        @Schema(description = "포탈 역할 (미입력 시 USER)", example = "USER", nullable = true)
        PortalRole role) {
}
