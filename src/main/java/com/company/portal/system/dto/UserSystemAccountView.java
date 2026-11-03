package com.company.portal.system.dto;

import java.time.Instant;

import com.company.portal.system.domain.UserSystemAccountEntity;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "사용자 하위 시스템 계정 정보 (비밀값 미포함)")
public record UserSystemAccountView(
        @Schema(description = "하위 시스템 ID", example = "DISASTER")
        String systemId,
        @Schema(description = "하위 시스템 로그인 ID", example = "external-user-01")
        String externalLoginId,
        @Schema(description = "비밀값 등록 여부", example = "true")
        boolean secretConfigured,
        @Schema(description = "최초 등록 일시")
        Instant createdAt,
        @Schema(description = "최근 수정 일시")
        Instant updatedAt) {

    public static UserSystemAccountView from(UserSystemAccountEntity account) {
        return new UserSystemAccountView(
                account.getSystemId(),
                account.getExternalLoginId(),
                true,
                account.getCreatedAt(),
                account.getUpdatedAt());
    }
}
