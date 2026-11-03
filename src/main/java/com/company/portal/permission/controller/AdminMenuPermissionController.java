package com.company.portal.permission.controller;

import java.util.List;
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
import com.company.portal.permission.domain.MenuAuthRequestStatus;
import com.company.portal.permission.dto.MenuAuthRequestView;
import com.company.portal.permission.dto.MenuDecisionRequest;
import com.company.portal.permission.dto.RejectMenuAuthRequest;
import com.company.portal.permission.dto.RevokeMenuAuthorizationRequest;
import com.company.portal.permission.dto.UserMenuAuthorizationView;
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
@RequestMapping("/api/v1/admin")
@SecurityRequirement(name = "sessionCookie")
@Tag(name = "Admin Menu Permissions", description = "ADMIN 역할이 필요한 신청 처리 및 권한 회수 API")
public class AdminMenuPermissionController {

    private final MenuPermissionService permissionService;

    public AdminMenuPermissionController(MenuPermissionService permissionService) {
        this.permissionService = permissionService;
    }

    @GetMapping("/menu-requests")
    @Operation(summary = "메뉴 권한 신청 목록 조회", description = "상태별 신청을 페이지 단위로 조회합니다. 기본 상태는 PENDING입니다.")
    public ApiResponse<PageResponse<MenuAuthRequestView>> getRequests(
            @RequestParam(defaultValue = "PENDING") MenuAuthRequestStatus status,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        Page<MenuAuthRequestView> requests =
                permissionService.findAdminRequests(status, page, size);
        return ApiResponse.success(
                "메뉴 권한 신청 목록을 조회했습니다.",
                PageResponse.from(requests, requests.getContent()));
    }

    @PostMapping("/menu-requests/{requestId}/approve")
    @SecurityRequirement(name = "csrfToken")
    @Operation(summary = "메뉴 권한 승인", description = "대기 신청을 승인하고 현재 사용자 메뉴 권한을 생성 또는 재활성화합니다.")
    public ApiResponse<MenuAuthRequestView> approveRequest(
            @AuthenticationPrincipal PortalUserPrincipal principal,
            @PathVariable UUID requestId,
            @Valid @RequestBody MenuDecisionRequest request) {
        return ApiResponse.success(
                "메뉴 권한 신청을 승인했습니다.",
                permissionService.approveRequest(principal.userId(), requestId, request.reason()));
    }

    @PostMapping("/menu-requests/{requestId}/reject")
    @SecurityRequirement(name = "csrfToken")
    @Operation(summary = "메뉴 권한 반려", description = "대기 신청을 반려하고 반려 사유를 이력에 보관합니다.")
    public ApiResponse<MenuAuthRequestView> rejectRequest(
            @AuthenticationPrincipal PortalUserPrincipal principal,
            @PathVariable UUID requestId,
            @Valid @RequestBody RejectMenuAuthRequest request) {
        return ApiResponse.success(
                "메뉴 권한 신청을 반려했습니다.",
                permissionService.rejectRequest(principal.userId(), requestId, request.reason()));
    }

    @GetMapping("/menu-authorizations/users/{userId}")
    @Operation(summary = "사용자 메뉴 권한 조회", description = "사용자의 현재 및 회수된 메뉴 권한 정보를 조회합니다.")
    public ApiResponse<List<UserMenuAuthorizationView>> getUserAuthorizations(
            @PathVariable UUID userId) {
        return ApiResponse.success(
                "사용자 메뉴 권한을 조회했습니다.",
                permissionService.findUserAuthorizations(userId));
    }

    @PostMapping("/menu-authorizations/users/{userId}/{systemId}/{menuCode}/revoke")
    @SecurityRequirement(name = "csrfToken")
    @Operation(summary = "사용자 메뉴 권한 회수", description = "활성 권한을 회수하고 승인 이력에 회수 사유를 기록합니다.")
    public ApiResponse<UserMenuAuthorizationView> revokeAuthorization(
            @AuthenticationPrincipal PortalUserPrincipal principal,
            @PathVariable UUID userId,
            @PathVariable String systemId,
            @PathVariable String menuCode,
            @Valid @RequestBody RevokeMenuAuthorizationRequest request) {
        return ApiResponse.success(
                "사용자 메뉴 권한을 회수했습니다.",
                permissionService.revokeAuthorization(
                        principal.userId(),
                        userId,
                        systemId,
                        menuCode,
                        request.reason()));
    }
}
