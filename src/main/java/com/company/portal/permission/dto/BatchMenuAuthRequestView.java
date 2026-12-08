package com.company.portal.permission.dto;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "메뉴 권한 일괄 신청 결과")
public record BatchMenuAuthRequestView(
        @Schema(description = "업무 시스템 ID")
        String systemId,
        @Schema(description = "처리된 신청 건수")
        int requestedCount,
        @Schema(description = "생성된 신청 이력")
        List<MenuAuthRequestView> requests) {
}
