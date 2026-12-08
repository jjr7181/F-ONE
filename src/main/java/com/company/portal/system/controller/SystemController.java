package com.company.portal.system.controller;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.company.portal.common.response.ApiResponse;
import com.company.portal.common.response.PageResponse;
import com.company.portal.menu.dto.MenuView;
import com.company.portal.menu.service.MenuQueryService;
import com.company.portal.system.dto.CreateSystemRequest;
import com.company.portal.system.dto.SystemView;
import com.company.portal.system.dto.UpdateSystemRequest;
import com.company.portal.system.service.SystemDeletionService;
import com.company.portal.system.service.SystemService;
import com.company.portal.user.service.PortalUserPrincipal;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

@RestController
@RequestMapping("/api/v1/systems")
@SecurityRequirement(name = "sessionCookie")
@Tag(name = "Systems", description = "ADMIN 역할이 필요한 하위 업무 시스템 관리 API")
public class SystemController {

    private final SystemService systemService;
    private final MenuQueryService menuQueryService;
    private final SystemDeletionService systemDeletionService;

    public SystemController(
            SystemService systemService,
            MenuQueryService menuQueryService,
            SystemDeletionService systemDeletionService) {
        this.systemService = systemService;
        this.menuQueryService = menuQueryService;
        this.systemDeletionService = systemDeletionService;
    }

    @GetMapping
    @Operation(summary = "업무 시스템 목록 조회", description = "등록된 하위 업무 시스템을 ID 순으로 조회합니다.")
    public ApiResponse<List<SystemView>> getSystems() {
        return ApiResponse.success("업무 시스템 목록을 조회했습니다.", systemService.findSystems());
    }

    @GetMapping("/{systemId}")
    @Operation(summary = "업무 시스템 상세 조회", description = "시스템 ID로 업무 시스템 정보를 조회합니다.")
    public ApiResponse<SystemView> getSystem(@PathVariable String systemId) {
        return ApiResponse.success("업무 시스템 정보를 조회했습니다.", systemService.findSystem(systemId));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @SecurityRequirement(name = "csrfToken")
    @Operation(summary = "업무 시스템 등록", description = "시스템 URL은 절대 HTTP 또는 HTTPS URL이어야 합니다.")
    public ApiResponse<SystemView> createSystem(@Valid @RequestBody CreateSystemRequest request) {
        return ApiResponse.success("업무 시스템을 등록했습니다.", systemService.createSystem(request));
    }

    @PatchMapping("/{systemId}")
    @SecurityRequirement(name = "csrfToken")
    @Operation(summary = "업무 시스템 수정", description = "시스템 URL, 표시 정보 및 사용 여부를 수정합니다.")
    public ApiResponse<SystemView> updateSystem(
            @PathVariable String systemId,
            @Valid @RequestBody UpdateSystemRequest request) {
        return ApiResponse.success(
                "업무 시스템 정보를 수정했습니다.",
                systemService.updateSystem(systemId, request));
    }

    @DeleteMapping("/{systemId}")
    @SecurityRequirement(name = "csrfToken")
    @Operation(summary = "업무 시스템 삭제", description = "비활성화된 시스템과 연관된 메뉴, 권한, 신청, SSO 이력을 모두 물리 삭제합니다. 복구할 수 없습니다.")
    public ApiResponse<Void> deleteSystem(
            @AuthenticationPrincipal PortalUserPrincipal principal,
            @PathVariable String systemId) {
        systemDeletionService.deleteSystem(systemId, principal.userId());
        return ApiResponse.success("업무 시스템을 삭제했습니다.", null);
    }

    @GetMapping("/{systemId}/menus")
    @Operation(summary = "시스템별 메뉴 조회", description = "하위 시스템에서 동기화된 전체 메뉴를 활성 여부와 관계없이 조회합니다.")
    public ApiResponse<PageResponse<MenuView>> getSystemMenus(
            @PathVariable String systemId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        Page<MenuView> menus = menuQueryService.findSystemMenus(systemId, page, size);
        return ApiResponse.success(
                "시스템 메뉴를 조회했습니다.",
                PageResponse.from(menus, menus.getContent()));
    }
}
