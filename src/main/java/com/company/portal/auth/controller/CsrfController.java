package com.company.portal.auth.controller;

import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.company.portal.common.response.ApiResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication", description = "인증 및 세션 보안 API")
public class CsrfController {

    @GetMapping("/csrf")
    @Operation(
            summary = "CSRF 토큰 조회",
            description = "로그인 및 상태 변경 요청에 사용할 CSRF 토큰을 조회합니다.")
    public ApiResponse<CsrfTokenResponse> getCsrfToken(CsrfToken csrfToken) {
        return ApiResponse.success(
                "CSRF 토큰을 조회했습니다.",
                new CsrfTokenResponse(csrfToken.getHeaderName(), csrfToken.getToken()));
    }

    public record CsrfTokenResponse(String headerName, String token) {
    }
}
