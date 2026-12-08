package com.company.portal.permission.dto;

import java.time.Instant;
import java.util.UUID;

import com.company.portal.permission.domain.MenuAuthRequestEntity;
import com.company.portal.permission.domain.MenuAuthRequestStatus;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "메뉴 권한 신청 및 처리 이력")
public record MenuAuthRequestView(
        @Schema(description = "신청 ID")
        UUID requestId,
        @Schema(description = "신청 사용자 ID")
        UUID userId,
        @Schema(description = "시스템 ID")
        String systemId,
        @Schema(description = "시스템명", nullable = true)
        String systemName,
        @Schema(description = "메뉴 코드")
        String menuCode,
        @Schema(description = "메뉴명", nullable = true)
        String menuName,
        @Schema(description = "신청 상태", example = "PENDING")
        MenuAuthRequestStatus status,
        @Schema(description = "신청 사유", nullable = true)
        String requestMessage,
        @Schema(description = "처리 사유", nullable = true)
        String decisionReason,
        @Schema(description = "신청 일시")
        Instant requestedAt,
        @Schema(description = "처리 일시", nullable = true)
        Instant processedAt,
        @Schema(description = "처리자 사용자 ID", nullable = true)
        UUID processedBy) {

    public static MenuAuthRequestView from(MenuAuthRequestEntity request) {
        return new MenuAuthRequestView(
                request.getRequestId(),
                request.getUserId(),
                request.getSystemId(),
                null,
                request.getMenuCode(),
                null,
                request.getStatus(),
                request.getRequestMessage(),
                request.getDecisionReason(),
                request.getRequestedAt(),
                request.getProcessedAt(),
                request.getProcessedBy());
    }

    public MenuAuthRequestView withNames(String systemName, String menuName) {
        return new MenuAuthRequestView(
                requestId, userId, systemId, systemName, menuCode, menuName,
                status, requestMessage, decisionReason, requestedAt, processedAt, processedBy);
    }
}
