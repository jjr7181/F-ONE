package com.company.portal.menu.dto;

import java.time.Instant;
import java.util.UUID;

import com.company.portal.menu.domain.MenuSyncRunEntity;
import com.company.portal.menu.domain.MenuSyncStatus;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "메뉴 동기화 실행 결과")
public record MenuSyncRunView(
        @Schema(description = "동기화 실행 ID")
        UUID syncRunId,
        @Schema(description = "업무 시스템 ID")
        String systemId,
        @Schema(description = "실행 상태", example = "SUCCEEDED")
        MenuSyncStatus status,
        @Schema(description = "시작 일시")
        Instant startedAt,
        @Schema(description = "완료 일시", nullable = true)
        Instant finishedAt,
        @Schema(description = "수집한 메뉴 수")
        int menuCount,
        @Schema(description = "신규 메뉴 수")
        int addedCount,
        @Schema(description = "변경 메뉴 수")
        int updatedCount,
        @Schema(description = "비활성화 메뉴 수")
        int deactivatedCount,
        @Schema(description = "오류 코드", nullable = true)
        String errorCode,
        @Schema(description = "오류 요약", nullable = true)
        String errorMessage) {

    public static MenuSyncRunView from(MenuSyncRunEntity run) {
        return new MenuSyncRunView(
                run.getSyncRunId(),
                run.getSystemId(),
                run.getStatus(),
                run.getStartedAt(),
                run.getFinishedAt(),
                run.getMenuCount(),
                run.getAddedCount(),
                run.getUpdatedCount(),
                run.getDeactivatedCount(),
                run.getErrorCode(),
                run.getErrorMessage());
    }
}
