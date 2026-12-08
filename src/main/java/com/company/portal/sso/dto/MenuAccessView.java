package com.company.portal.sso.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "SSO 미사용 시스템에 대한 메뉴 접근 재검증 결과")
public record MenuAccessView(
        @Schema(description = "대상 업무 시스템 ID", example = "DUMMY_EXTERNAL")
        String systemId,
        @Schema(description = "대상 메뉴 코드", example = "TRAINING_LIST")
        String menuCode,
        @Schema(description = "실제 접근에 사용할 최종 URL(Backend가 검증된 시스템/메뉴 정보로 계산)")
        String targetUrl) {
}
