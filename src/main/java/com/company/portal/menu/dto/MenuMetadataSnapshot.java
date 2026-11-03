package com.company.portal.menu.dto;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "하위 시스템 전체 메뉴 스냅샷")
public record MenuMetadataSnapshot(
        @Schema(description = "시스템 ID", example = "DISASTER")
        String systemId,
        @Schema(description = "메타데이터 스키마 버전", example = "1")
        int version,
        @Schema(description = "해당 시스템의 전체 메뉴 목록")
        List<MenuMetadataItem> menus) {
}
