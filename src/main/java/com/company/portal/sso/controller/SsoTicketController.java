package com.company.portal.sso.controller;

import jakarta.validation.Valid;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.company.portal.common.response.ApiResponse;
import com.company.portal.sso.dto.MenuAccessRequest;
import com.company.portal.sso.dto.MenuAccessView;
import com.company.portal.sso.service.SsoTicketService;
import com.company.portal.user.service.PortalUserPrincipal;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

@Validated
@RestController
@RequestMapping("/api/v1/sso/tickets")
@Tag(name = "Single Sign-On", description = "비SSO 시스템 메뉴 접근 재검증 API")
public class SsoTicketController {

    private final SsoTicketService ssoTicketService;

    public SsoTicketController(SsoTicketService ssoTicketService) {
        this.ssoTicketService = ssoTicketService;
    }

    @PostMapping("/menu-access")
    @SecurityRequirement(name = "sessionCookie")
    @SecurityRequirement(name = "csrfToken")
    @Operation(
            summary = "비SSO 시스템 메뉴 접근 재검증",
            description = "비SSO 방식으로 접속하는 시스템의 메뉴 접근 권한을 다시 확인합니다.")
    public ApiResponse<MenuAccessView> verifyMenuAccess(
            @AuthenticationPrincipal PortalUserPrincipal principal,
            @Valid @RequestBody MenuAccessRequest request) {
        return ApiResponse.success(
                "메뉴 접근 권한을 확인했습니다.",
                ssoTicketService.verifyMenuAccess(principal.userId(), request));
    }
}
