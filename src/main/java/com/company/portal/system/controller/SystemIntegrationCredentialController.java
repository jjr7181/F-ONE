package com.company.portal.system.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.company.portal.common.response.ApiResponse;
import com.company.portal.system.dto.SaveSystemIntegrationCredentialRequest;
import com.company.portal.system.dto.SystemIntegrationCredentialView;
import com.company.portal.system.service.SystemIntegrationCredentialService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/systems/{systemId}/integration-credentials")
@SecurityRequirement(name = "sessionCookie")
@Tag(name = "System Integration Credentials", description = "관리자 전용 하위 시스템 HMAC 설정 API")
public class SystemIntegrationCredentialController {

    private final SystemIntegrationCredentialService credentialService;

    public SystemIntegrationCredentialController(
            SystemIntegrationCredentialService credentialService) {
        this.credentialService = credentialService;
    }

    @GetMapping
    @Operation(
            summary = "서버 간 인증 설정 조회",
            description = "API Key 식별자와 비밀키 설정 여부만 반환하며 비밀키는 조회할 수 없습니다.")
    public ApiResponse<SystemIntegrationCredentialView> getCredential(
            @PathVariable String systemId) {
        return ApiResponse.success(
                "서버 간 인증 설정을 조회했습니다.",
                credentialService.findCredential(systemId));
    }

    @PutMapping
    @SecurityRequirement(name = "csrfToken")
    @Operation(
            summary = "서버 간 인증 설정 등록 또는 교체",
            description = "비밀키는 AES-GCM으로 암호화하여 저장하고 API 응답에 포함하지 않습니다.")
    public ApiResponse<SystemIntegrationCredentialView> saveCredential(
            @PathVariable String systemId,
            @Valid @RequestBody SaveSystemIntegrationCredentialRequest request) {
        return ApiResponse.success(
                "서버 간 인증 설정을 저장했습니다.",
                credentialService.saveCredential(systemId, request));
    }
}
