package com.company.portal.menu.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "하위 시스템 메뉴 메타데이터")
public record MenuMetadataItem(
        @Schema(description = "시스템 내 안정적인 메뉴 코드", example = "TRAINING_LIST")
        String menuCode,
        @Schema(description = "부모 메뉴 코드; 최상위 메뉴는 null", example = "TRAINING", nullable = true)
        String parentCode,
        @Schema(description = "메뉴명", example = "훈련 현황")
        String menuName,
        @Schema(description = "임베디드 화면 기준 상대 경로", example = "/embed/training/list")
        String menuUrl,
        @Schema(description = "형제 메뉴 내 정렬 순서", example = "1")
        int sortOrder,
        @Schema(description = "하위 시스템 사용 여부", example = "Y", allowableValues = {"Y", "N"})
        String useYn) {
}
