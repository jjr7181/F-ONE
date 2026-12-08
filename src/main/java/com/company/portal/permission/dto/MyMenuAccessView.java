package com.company.portal.permission.dto;

import java.time.Instant;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "로그인 사용자의 시스템 메뉴 접근 신청 및 권한")
public record MyMenuAccessView(
        String systemId,
        String systemName,
        String menuCode,
        String menuName,
        String menuUrl,
        String status,
        Instant requestedAt,
        Instant grantedAt,
        String decisionReason) {
}
