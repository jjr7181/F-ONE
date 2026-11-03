package com.company.portal.system.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.company.portal.common.response.ApiResponse;
import com.company.portal.system.dto.SaveUserSystemAccountRequest;
import com.company.portal.system.dto.UserSystemAccountView;
import com.company.portal.system.service.UserSystemAccountService;
import com.company.portal.user.service.PortalUserPrincipal;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

import org.springframework.security.core.annotation.AuthenticationPrincipal;

@RestController
@RequestMapping("/api/v1/me/system-accounts")
@SecurityRequirement(name = "sessionCookie")
@Tag(name = "System Accounts", description = "로그인 사용자 본인의 하위 시스템 계정 관리 API")
public class UserSystemAccountController {

    private final UserSystemAccountService accountService;

    public UserSystemAccountController(UserSystemAccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping
    @Operation(
            summary = "내 하위 시스템 계정 목록 조회",
            description = "현재 사용자의 매핑 정보만 조회하며 비밀값은 반환하지 않습니다.")
    public ApiResponse<List<UserSystemAccountView>> getMySystemAccounts(
            @AuthenticationPrincipal PortalUserPrincipal principal) {
        return ApiResponse.success(
                "하위 시스템 계정 목록을 조회했습니다.",
                accountService.findAccounts(principal.userId()));
    }

    @PutMapping("/{systemId}")
    @SecurityRequirement(name = "csrfToken")
    @Operation(
            summary = "내 하위 시스템 계정 등록 또는 수정",
            description = "현재 사용자의 시스템 계정 비밀값은 AES-GCM으로 암호화해 저장하고 응답에서 제외합니다.")
    public ApiResponse<UserSystemAccountView> saveMySystemAccount(
            @AuthenticationPrincipal PortalUserPrincipal principal,
            @PathVariable String systemId,
            @Valid @RequestBody SaveUserSystemAccountRequest request) {
        return ApiResponse.success(
                "하위 시스템 계정 정보를 저장했습니다.",
                accountService.saveAccount(principal.userId(), systemId, request));
    }
}
