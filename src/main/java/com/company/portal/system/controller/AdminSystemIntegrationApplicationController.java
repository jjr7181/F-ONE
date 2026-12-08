package com.company.portal.system.controller;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.company.portal.common.response.ApiResponse;
import com.company.portal.common.response.PageResponse;
import com.company.portal.menu.dto.MenuSyncRunView;
import com.company.portal.menu.service.MenuSyncService;
import com.company.portal.menu.service.SyntheticMenuService;
import com.company.portal.system.domain.SystemIntegrationApplicationStatus;
import com.company.portal.system.dto.SystemApplicationDecisionRequest;
import com.company.portal.system.dto.SystemIntegrationApplicationView;
import com.company.portal.system.service.SystemIntegrationApplicationService;
import com.company.portal.user.service.PortalUserPrincipal;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

@Validated
@RestController
@RequestMapping("/api/v1/admin/system-applications")
@SecurityRequirement(name = "sessionCookie")
@Tag(name = "Admin System Integration Applications", description = "관리자 시스템 등록 신청 승인 API")
public class AdminSystemIntegrationApplicationController {

    private final SystemIntegrationApplicationService service;
    private final MenuSyncService menuSyncService;
    private final SyntheticMenuService syntheticMenuService;

    public AdminSystemIntegrationApplicationController(SystemIntegrationApplicationService service,
            MenuSyncService menuSyncService, SyntheticMenuService syntheticMenuService) {
        this.service = service;
        this.menuSyncService = menuSyncService;
        this.syntheticMenuService = syntheticMenuService;
    }

    @GetMapping
    @Operation(summary = "시스템 등록 신청 목록")
    public ApiResponse<PageResponse<SystemIntegrationApplicationView>> list(
            @RequestParam(defaultValue = "PENDING") SystemIntegrationApplicationStatus status,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        Page<SystemIntegrationApplicationView> result = service.findAdminQueue(status, page, size);
        return ApiResponse.success("시스템 등록 신청을 조회했습니다.", PageResponse.from(result, result.getContent()));
    }

    @PostMapping("/{applicationId}/approve")
    @SecurityRequirement(name = "csrfToken")
    @Operation(summary = "시스템 등록 신청 승인", description = "SSO 사용 시스템은 시스템을 등록한 뒤 메뉴 동기화를 실행하고, "
            + "SSO 미사용 시스템은 F-ONE이 생성하는 단일 합성 메뉴를 등록합니다.")
    public ApiResponse<SystemIntegrationApplicationView> approve(
            @AuthenticationPrincipal PortalUserPrincipal principal,
            @PathVariable UUID applicationId) {
        SystemIntegrationApplicationView application = service.approve(principal.userId(), applicationId);
        if (application.ssoRequired()) {
            MenuSyncRunView run = menuSyncService.synchronize(application.systemId());
            service.recordMenuSync(applicationId, run.syncRunId(), run.status().name(), run.errorMessage());
        } else {
            syntheticMenuService.ensureSyntheticMenu(application.systemId(), application.systemName(), "/");
            service.recordMenuSync(applicationId, null, "SYNTHETIC", null);
        }
        return ApiResponse.success("시스템 신청을 승인하고 메뉴 동기화를 처리했습니다.",
                service.findApplication(applicationId));
    }

    @PostMapping("/{applicationId}/reject")
    @SecurityRequirement(name = "csrfToken")
    @Operation(summary = "시스템 등록 신청 반려", description = "반려 사유를 필수로 기록합니다.")
    public ApiResponse<SystemIntegrationApplicationView> reject(
            @AuthenticationPrincipal PortalUserPrincipal principal,
            @PathVariable UUID applicationId,
            @Valid @RequestBody SystemApplicationDecisionRequest request) {
        return ApiResponse.success("시스템 등록 신청을 반려했습니다.",
                service.reject(principal.userId(), applicationId, request.reason()));
    }
}
