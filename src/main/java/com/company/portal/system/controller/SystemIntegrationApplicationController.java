package com.company.portal.system.controller;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.validation.annotation.Validated;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.company.portal.common.response.ApiResponse;
import com.company.portal.common.response.PageResponse;
import com.company.portal.system.dto.SubmitSystemIntegrationApplicationRequest;
import com.company.portal.system.dto.SystemIntegrationApplicationView;
import com.company.portal.system.dto.SystemIntegrationTestRequest;
import com.company.portal.system.dto.SystemIntegrationTestView;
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
@RequestMapping("/api/v1/system-applications")
@SecurityRequirement(name = "sessionCookie")
@Tag(name = "System Integration Applications", description = "사용자 시스템 등록 신청 API")
public class SystemIntegrationApplicationController {

    private final SystemIntegrationApplicationService service;

    public SystemIntegrationApplicationController(SystemIntegrationApplicationService service) {
        this.service = service;
    }

    @PostMapping("/test")
    @SecurityRequirement(name = "csrfToken")
    @Operation(summary = "시스템 연동 전체 테스트", description = "URL, 메뉴 API와 응답 구조를 검증하고, 자동 로그인 사용 시 활성 메뉴로 외부 로그인 API까지 확인한 뒤에만 신청용 테스트 증명을 발급합니다. "
            + "SSO 미사용이면 메뉴 API와 외부 로그인 검증을 생략합니다. handoff 코드는 반환하지 않으며 iframe 세션은 검증하지 않습니다.")
    public ApiResponse<SystemIntegrationTestView> test(
            @AuthenticationPrincipal PortalUserPrincipal principal,
            @Valid @RequestBody SystemIntegrationTestRequest request) {
        return ApiResponse.success("연동 테스트가 완료되었습니다.",
                service.test(principal.userId(), request.config(), request.resolvedSsoRequired()));
    }

    @PostMapping
    @SecurityRequirement(name = "csrfToken")
    @Operation(summary = "시스템 등록 신청", description = "유효한 사전 테스트 증명에 연결된 신청만 접수합니다.")
    public ApiResponse<SystemIntegrationApplicationView> submit(
            @AuthenticationPrincipal PortalUserPrincipal principal,
            @Valid @RequestBody SubmitSystemIntegrationApplicationRequest request) {
        return ApiResponse.success("시스템 등록 신청을 접수했습니다.", service.submit(principal.userId(), request));
    }

    @GetMapping("/me")
    @Operation(summary = "내 시스템 등록 신청 이력", description = "로그인 사용자의 신청 내역만 조회합니다.")
    public ApiResponse<PageResponse<SystemIntegrationApplicationView>> mine(
            @AuthenticationPrincipal PortalUserPrincipal principal,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        Page<SystemIntegrationApplicationView> result = service.findMine(principal.userId(), page, size);
        return ApiResponse.success("내 시스템 등록 신청을 조회했습니다.", PageResponse.from(result, result.getContent()));
    }

    @PostMapping("/{applicationId}/cancel")
    @SecurityRequirement(name = "csrfToken")
    @Operation(summary = "시스템 등록 신청 취소", description = "본인의 대기 중인 신청만 취소할 수 있습니다.")
    public ApiResponse<SystemIntegrationApplicationView> cancel(
            @AuthenticationPrincipal PortalUserPrincipal principal,
            @PathVariable UUID applicationId) {
        return ApiResponse.success(
                "시스템 등록 신청을 취소했습니다.",
                service.cancel(principal.userId(), applicationId));
    }
}
