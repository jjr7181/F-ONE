package com.company.portal.permission.dto;

import java.time.Instant;
import java.util.UUID;

import com.company.portal.permission.domain.UserMenuAuthorizationEntity;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "사용자 현재 메뉴 권한")
public record UserMenuAuthorizationView(
        @Schema(description = "사용자 ID")
        UUID userId,
        @Schema(description = "시스템 ID")
        String systemId,
        @Schema(description = "메뉴 코드")
        String menuCode,
        @Schema(description = "승인자 사용자 ID")
        UUID grantedBy,
        @Schema(description = "승인 일시")
        Instant grantedAt,
        @Schema(description = "현재 권한 활성 여부")
        boolean active,
        @Schema(description = "회수자 사용자 ID", nullable = true)
        UUID revokedBy,
        @Schema(description = "회수 일시", nullable = true)
        Instant revokedAt) {

    public static UserMenuAuthorizationView from(UserMenuAuthorizationEntity authorization) {
        return new UserMenuAuthorizationView(
                authorization.getUserId(),
                authorization.getSystemId(),
                authorization.getMenuCode(),
                authorization.getGrantedBy(),
                authorization.getGrantedAt(),
                authorization.isActive(),
                authorization.getRevokedBy(),
                authorization.getRevokedAt());
    }
}
