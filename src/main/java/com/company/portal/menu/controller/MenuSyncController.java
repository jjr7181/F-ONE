package com.company.portal.menu.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.company.portal.common.response.ApiResponse;
import com.company.portal.menu.dto.MenuSyncRunView;
import com.company.portal.menu.service.MenuSyncRunService;
import com.company.portal.menu.service.MenuSyncService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

@Validated
@RestController
@RequestMapping("/api/v1/systems/{systemId}/menu-syncs")
@SecurityRequirement(name = "sessionCookie")
@Tag(name = "Menu Synchronization", description = "관리자 전용 메뉴 메타데이터 동기화 API")
public class MenuSyncController {

    private final MenuSyncService menuSyncService;
    private final MenuSyncRunService runService;

    public MenuSyncController(
            MenuSyncService menuSyncService,
            MenuSyncRunService runService) {
        this.menuSyncService = menuSyncService;
        this.runService = runService;
    }

    @PostMapping
    @SecurityRequirement(name = "csrfToken")
    @Operation(
            summary = "시스템 메뉴 동기화 실행",
            description = "하위 시스템의 전체 메뉴 스냅샷을 검증한 뒤 트랜잭션으로 반영합니다. 실패하면 기존 메뉴를 변경하지 않습니다.")
    public ApiResponse<MenuSyncRunView> synchronize(@PathVariable String systemId) {
        return ApiResponse.success(
                "메뉴 동기화 요청을 처리했습니다. 상세 성공 여부는 data.status를 확인하세요.",
                menuSyncService.synchronize(systemId));
    }

    @GetMapping
    @Operation(summary = "메뉴 동기화 이력 조회", description = "시스템별 최근 메뉴 동기화 결과를 조회합니다.")
    public ApiResponse<List<MenuSyncRunView>> getRuns(
            @PathVariable String systemId,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int limit) {
        return ApiResponse.success(
                "메뉴 동기화 이력을 조회했습니다.",
                runService.findRuns(systemId, limit));
    }

    @GetMapping("/{syncRunId}")
    @Operation(summary = "메뉴 동기화 결과 상세 조회", description = "시스템 ID와 실행 ID로 동기화 결과를 조회합니다.")
    public ApiResponse<MenuSyncRunView> getRun(
            @PathVariable String systemId,
            @PathVariable UUID syncRunId) {
        return ApiResponse.success(
                "메뉴 동기화 결과를 조회했습니다.",
                runService.findRun(systemId, syncRunId));
    }
}
