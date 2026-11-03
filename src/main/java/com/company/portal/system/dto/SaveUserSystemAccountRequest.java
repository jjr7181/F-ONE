package com.company.portal.system.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "사용자 하위 시스템 계정 등록 또는 수정 요청")
public record SaveUserSystemAccountRequest(
        @NotBlank
        @Size(max = 100)
        @Schema(description = "하위 시스템 로그인 ID", example = "external-user-01")
        String externalLoginId,

        @NotBlank
        @Size(max = 256)
        @Schema(
                description = "하위 시스템 인증 비밀값. 암호화 저장되며 응답에는 반환되지 않습니다.",
                example = "ExternalSystemSecret!",
                accessMode = Schema.AccessMode.WRITE_ONLY)
        String secret) {
}
