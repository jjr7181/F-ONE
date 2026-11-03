package com.company.portal.menu.dto;

import java.time.Instant;

import com.company.portal.menu.domain.PortalMenuEntity;
import com.company.portal.menu.domain.SystemMenuEntity;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "동기화된 메뉴와 포탈 표시 정보")
public record MenuView(
        @Schema(description = "하위 시스템 ID")
        String systemId,
        @Schema(description = "시스템 내 안정적인 메뉴 코드")
        String menuCode,
        @Schema(description = "부모 메뉴 코드", nullable = true)
        String parentCode,
        @Schema(description = "하위 시스템 원본 메뉴명")
        String sourceMenuName,
        @Schema(description = "포탈 표시 메뉴명 (오버라이드가 없으면 원본 이름)")
        String menuName,
        @Schema(description = "하위 시스템 원본 메뉴 URL")
        String sourceMenuUrl,
        @Schema(description = "포탈 표시 메뉴 URL (오버라이드가 없으면 원본 URL)")
        String menuUrl,
        @Schema(description = "정렬 순서")
        int sortOrder,
        @Schema(description = "하위 시스템 사용 여부")
        String useYn,
        @Schema(description = "동기화된 메뉴의 활성 여부")
        boolean active,
        @Schema(description = "포탈 표시 여부")
        boolean visible,
        @Schema(description = "하위 시스템 메타데이터 형식 버전")
        int sourceVersion,
        @Schema(description = "마지막 동기화 일시")
        Instant lastSyncedAt) {

    public static MenuView from(SystemMenuEntity source, PortalMenuEntity portal) {
        return new MenuView(
                source.getSystemId(),
                source.getMenuCode(),
                source.getParentCode(),
                source.getMenuName(),
                portal == null || portal.getDisplayName() == null
                        ? source.getMenuName()
                        : portal.getDisplayName(),
                source.getMenuUrl(),
                portal == null || portal.getDisplayUrl() == null
                        ? source.getMenuUrl()
                        : portal.getDisplayUrl(),
                portal == null || portal.getSortOrder() == null
                        ? source.getSortOrder()
                        : portal.getSortOrder(),
                source.getUseYn(),
                source.isActive(),
                portal == null || portal.isVisible(),
                source.getSourceVersion(),
                source.getLastSyncedAt());
    }
}
