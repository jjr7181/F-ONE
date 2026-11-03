package com.company.portal.sso.dto;

import java.time.Instant;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "티켓 교환 결과. 서명된 하위 시스템 요청에 대해서만 반환됩니다.")
public record SsoTicketExchangeView(
        @Schema(description = "포탈 사용자 ID")
        UUID userId,
        @Schema(description = "포탈 표시 이름")
        String displayName,
        @Schema(description = "대상 업무 시스템 ID")
        String systemId,
        @Schema(description = "대상 메뉴 코드")
        String menuCode,
        @Schema(description = "하위 시스템 로그인 ID")
        String externalLoginId,
        @Schema(
                description = "하위 시스템 인증 비밀값. HTTPS 서버 간 응답으로만 전달되며 로그나 저장소에 남기지 마십시오.",
                accessMode = Schema.AccessMode.READ_ONLY)
        String externalSecret,
        @Schema(description = "티켓 발급 시각")
        Instant issuedAt,
        @Schema(description = "티켓 교환 시각")
        Instant exchangedAt) {
}
