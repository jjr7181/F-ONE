package com.company.portal.sso.dto;

import java.time.Instant;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "발급된 단회용 SSO 티켓")
public record SsoTicketView(
        @Schema(description = "일회성 티켓. 브라우저 fragment 등으로 안전하게 전달하고 URL query에는 넣지 않습니다.")
        String ticket,
        @Schema(description = "티켓 만료 시각")
        Instant expiresAt,
        @Schema(description = "대상 업무 시스템 ID", example = "DISASTER")
        String systemId,
        @Schema(description = "대상 메뉴 코드", example = "TRAINING_LIST")
        String menuCode) {
}
