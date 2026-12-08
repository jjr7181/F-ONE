package com.company.portal.sso.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.company.portal.common.response.ApiResponse;
import com.company.portal.sso.dto.SsoHandoffRequest;
import com.company.portal.sso.dto.SsoHandoffView;
import com.company.portal.sso.service.SsoHandoffService;
import com.company.portal.user.service.PortalUserPrincipal;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;

@Validated
@RestController
@RequestMapping("/api/v1/sso")
@SecurityRequirement(name = "sessionCookie")
@SecurityRequirement(name = "csrfToken")
public class SsoHandoffController {

    private final SsoHandoffService service;

    public SsoHandoffController(SsoHandoffService service) {
        this.service = service;
    }

    @PostMapping("/handoff")
    @Operation(summary = "외부 시스템 세션 연결 시작", description = "사용자 세션과 메뉴 권한을 검증한 뒤 외부 시스템 세션 연결을 시작합니다.")
    public ApiResponse<SsoHandoffView> create(
            @AuthenticationPrincipal PortalUserPrincipal principal,
            @Valid @RequestBody SsoHandoffRequest request) {
        return ApiResponse.success(
                "외부 시스템 세션 연결을 시작했습니다.",
                service.create(principal.userId(), request));
    }
}
