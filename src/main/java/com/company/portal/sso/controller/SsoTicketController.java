package com.company.portal.sso.controller;

import java.net.URI;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.company.portal.common.response.ApiResponse;
import com.company.portal.sso.dto.CreateSsoTicketRequest;
import com.company.portal.sso.dto.ExchangeSsoTicketRequest;
import com.company.portal.sso.dto.SsoTicketExchangeView;
import com.company.portal.sso.dto.SsoTicketView;
import com.company.portal.sso.service.SsoTicketService;
import com.company.portal.user.service.PortalUserPrincipal;

import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

@Validated
@RestController
@RequestMapping("/api/v1/sso/tickets")
@Tag(name = "Single Sign-On", description = "단회용 SSO 티켓 발급 및 하위 시스템 교환 API")
public class SsoTicketController {

    private final SsoTicketService ssoTicketService;

    public SsoTicketController(SsoTicketService ssoTicketService) {
        this.ssoTicketService = ssoTicketService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @SecurityRequirement(name = "sessionCookie")
    @SecurityRequirement(name = "csrfToken")
    @Operation(
            summary = "SSO 티켓 발급",
            description = "로그인 사용자의 활성 메뉴 권한을 확인하고 60초 유효한 단회용 티켓을 발급합니다.")
    public ApiResponse<SsoTicketView> issueTicket(
            @AuthenticationPrincipal PortalUserPrincipal principal,
            @Valid @RequestBody CreateSsoTicketRequest request) {
        return ApiResponse.success(
                "SSO 티켓을 발급했습니다.",
                ssoTicketService.issue(principal.userId(), request));
    }

    @PostMapping(path = "/exchange", consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "하위 시스템 SSO 티켓 교환",
            description = "시스템별 API 키와 HMAC-SHA-256 서명으로 인증된 서버 간 요청만 허용합니다.")
    @Parameters({
            @Parameter(name = "X-Portal-API-Key", in = ParameterIn.HEADER,
                    description = "대상 시스템에 등록된 API 키 ID", required = true),
            @Parameter(name = "X-Portal-Timestamp", in = ParameterIn.HEADER,
                    description = "Unix epoch 초", required = true),
            @Parameter(name = "X-Portal-Nonce", in = ParameterIn.HEADER,
                    description = "요청마다 새로 생성한 Base64URL nonce", required = true),
            @Parameter(name = "X-Portal-Signature", in = ParameterIn.HEADER,
                    description = "정규화 요청의 소문자 hex HMAC-SHA-256", required = true)
    })
    public ApiResponse<SsoTicketExchangeView> exchangeTicket(
            @Valid @RequestBody ExchangeSsoTicketRequest request,
            @RequestHeader(name = "X-Portal-API-Key", required = false) String apiKeyId,
            @RequestHeader(name = "X-Portal-Timestamp", required = false) String timestamp,
            @RequestHeader(name = "X-Portal-Nonce", required = false) String nonce,
            @RequestHeader(name = "X-Portal-Signature", required = false) String signature,
            HttpServletRequest servletRequest) {
        String requestTarget = servletRequest.getRequestURI();
        if (servletRequest.getQueryString() != null) {
            requestTarget += "?" + servletRequest.getQueryString();
        }
        URI requestUri = URI.create(requestTarget);
        return ApiResponse.success(
                "SSO 티켓을 교환했습니다.",
                ssoTicketService.exchange(
                        request,
                        apiKeyId,
                        timestamp,
                        nonce,
                        signature,
                        requestUri));
    }
}
