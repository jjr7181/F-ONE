package com.company.portal.user.dto;

import java.time.Instant;
import java.util.UUID;

import com.company.portal.user.domain.PortalRole;
import com.company.portal.user.domain.UserEntity;
import com.company.portal.user.domain.UserStatus;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "사용자 기본 정보")
public record UserView(
        @Schema(description = "사용자 ID", example = "89d1a499-8b7c-4e1f-b17d-b142423e97a1")
        UUID userId,
        @Schema(description = "로그인 ID", example = "employee001")
        String loginId,
        @Schema(description = "사용자 표시명", example = "홍길동")
        String displayName,
        @Schema(description = "이메일", example = "user@example.com", nullable = true)
        String email,
        @Schema(description = "포탈 역할", example = "USER")
        PortalRole role,
        @Schema(description = "계정 상태", example = "ACTIVE")
        UserStatus status,
        @Schema(description = "생성 일시", example = "2026-11-02T05:30:00Z")
        Instant createdAt,
        @Schema(description = "수정 일시", example = "2026-11-02T05:30:00Z")
        Instant updatedAt) {

    public static UserView from(UserEntity user) {
        return new UserView(
                user.getUserId(),
                user.getLoginId(),
                user.getDisplayName(),
                user.getEmail(),
                user.getRole(),
                user.getStatus(),
                user.getCreatedAt(),
                user.getUpdatedAt());
    }
}
