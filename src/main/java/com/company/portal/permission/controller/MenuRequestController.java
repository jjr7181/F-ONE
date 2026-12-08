package com.company.portal.permission.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.company.portal.common.response.ApiResponse;
import com.company.portal.common.response.PageResponse;
import com.company.portal.menu.dto.MenuView;
import com.company.portal.menu.service.MenuQueryService;
import com.company.portal.permission.dto.CreateMenuAuthRequest;
import com.company.portal.permission.dto.CreateBatchMenuAuthRequest;
import com.company.portal.permission.dto.BatchMenuAuthRequestView;
import com.company.portal.permission.dto.MenuAuthRequestView;
import com.company.portal.permission.service.MenuPermissionService;
import com.company.portal.user.service.PortalUserPrincipal;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

@Validated
@RestController
@RequestMapping("/api/v1/menu-requests")
@SecurityRequirement(name = "sessionCookie")
@Tag(name = "Menu Permission Requests", description = "로그인 사용자의 메뉴 권한 신청 API")
public class MenuRequestController {

    private final MenuPermissionService permissionService;
    private final MenuQueryService menuQueryService;

    public MenuRequestController(
            MenuPermissionService permissionService,
            MenuQueryService menuQueryService) {
        this.permissionService = permissionService;
        this.menuQueryService = menuQueryService;
    }

    @GetMapping("/requestable")
    @Operation(
            summary = "신청 가능 메뉴 조회",
            description = "활성 시스템/메뉴 중 현재 사용자가 이미 승인받았거나 신청 대기 중인 항목을 제외합니다.")
    public ApiResponse<List<MenuView>> getRequestableMenus(
            @AuthenticationPrincipal PortalUserPrincipal principal) {
        return ApiResponse.success(
                "신청 가능 메뉴를 조회했습니다.",
                menuQueryService.findRequestableMenus(principal.userId()));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @SecurityRequirement(name = "csrfToken")
    @Operation(summary = "메뉴 권한 신청", description = "활성화된 시스템 메뉴에 대해 사용자 본인의 권한을 신청합니다.")
    public ApiResponse<MenuAuthRequestView> createRequest(
            @AuthenticationPrincipal PortalUserPrincipal principal,
            @Valid @RequestBody CreateMenuAuthRequest request) {
        return ApiResponse.success(
                "메뉴 권한을 신청했습니다.",
                permissionService.requestMenu(principal.userId(), request));
    }

        @PostMapping("/batch")
        @ResponseStatus(HttpStatus.CREATED)
        @SecurityRequirement(name = "csrfToken")
        @Operation(summary = "메뉴 권한 일괄 신청", description = "검증에 성공한 여러 메뉴 권한을 하나의 트랜잭션으로 신청합니다.")
        public ApiResponse<BatchMenuAuthRequestView> createBatchRequest(
                        @AuthenticationPrincipal PortalUserPrincipal principal,
                        @Valid @RequestBody CreateBatchMenuAuthRequest request) {
                return ApiResponse.success(
                                "메뉴 권한을 일괄 신청했습니다.",
                                permissionService.requestMenus(principal.userId(), request));
        }

    @GetMapping("/me")
    @Operation(summary = "내 메뉴 권한 신청 이력 조회", description = "현재 사용자의 신청·승인·반려·취소·회수 이력을 조회합니다.")
    public ApiResponse<PageResponse<MenuAuthRequestView>> getMyRequests(
            @AuthenticationPrincipal PortalUserPrincipal principal,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        Page<MenuAuthRequestView> requests =
                permissionService.findMyRequests(principal.userId(), page, size);
        return ApiResponse.success(
                "메뉴 권한 신청 이력을 조회했습니다.",
                PageResponse.from(requests, requests.getContent()));
    }

    @PostMapping("/{requestId}/cancel")
    @SecurityRequirement(name = "csrfToken")
    @Operation(summary = "메뉴 권한 신청 취소", description = "본인의 대기 중인 신청만 취소할 수 있습니다.")
    public ApiResponse<MenuAuthRequestView> cancelRequest(
            @AuthenticationPrincipal PortalUserPrincipal principal,
            @PathVariable UUID requestId) {
        return ApiResponse.success(
                "메뉴 권한 신청을 취소했습니다.",
                permissionService.cancelRequest(principal.userId(), requestId));
    }
}
