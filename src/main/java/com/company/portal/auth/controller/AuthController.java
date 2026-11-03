package com.company.portal.auth.controller;

import java.nio.charset.StandardCharsets;

import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.company.portal.common.response.ApiResponse;
import com.company.portal.user.dto.UserView;
import com.company.portal.user.service.PortalUserPrincipal;
import com.company.portal.user.service.UserService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication", description = "로그인, 로그아웃 및 로그인 사용자 조회 API")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;
    private final SessionRegistry sessionRegistry;
    private final CsrfTokenRepository csrfTokenRepository;
    private final UserService userService;

    public AuthController(
            AuthenticationManager authenticationManager,
            SecurityContextRepository securityContextRepository,
            SessionRegistry sessionRegistry,
            CsrfTokenRepository csrfTokenRepository,
            UserService userService) {
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
        this.sessionRegistry = sessionRegistry;
        this.csrfTokenRepository = csrfTokenRepository;
        this.userService = userService;
    }

    @PostMapping("/login")
    @SecurityRequirement(name = "csrfToken")
    @Operation(
            summary = "로그인",
            description = "로그인 ID와 비밀번호를 검증하고 서버 세션을 발급합니다. 먼저 CSRF 토큰을 조회해 요청 헤더에 포함해야 합니다.")
    public ApiResponse<LoginResponse> login(
            @Valid @RequestBody LoginRequest requestBody,
            HttpServletRequest request,
            HttpServletResponse response) {
        if (requestBody.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BadCredentialsException("Invalid credentials");
        }
        Authentication authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(
                        requestBody.loginId(),
                        requestBody.password()));

        HttpSession existingSession = request.getSession(false);
        if (existingSession != null) {
            sessionRegistry.removeSessionInformation(existingSession.getId());
            request.changeSessionId();
        }

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);
        csrfTokenRepository.saveToken(null, request, response);
        sessionRegistry.registerNewSession(
                request.getSession(true).getId(),
                authentication.getPrincipal());

        if (!(authentication.getPrincipal() instanceof PortalUserPrincipal principal)) {
            throw new IllegalStateException("Unexpected authenticated principal type");
        }
        return ApiResponse.success(
                "로그인했습니다.",
                new LoginResponse(userService.findUser(principal.userId())));
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.OK)
    @SecurityRequirement(name = "sessionCookie")
    @SecurityRequirement(name = "csrfToken")
    @Operation(summary = "로그아웃", description = "현재 세션을 무효화하고 CSRF 쿠키를 삭제합니다.")
    public ApiResponse<Void> logout(
            HttpServletRequest request,
            HttpServletResponse response) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            sessionRegistry.removeSessionInformation(session.getId());
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
        csrfTokenRepository.saveToken(null, request, response);
        return ApiResponse.success("로그아웃했습니다.", null);
    }

    @GetMapping("/me")
    @SecurityRequirement(name = "sessionCookie")
    @Operation(summary = "로그인 사용자 조회", description = "현재 로그인한 사용자의 최신 정보를 조회합니다.")
    public ApiResponse<UserView> getCurrentUser(
            @AuthenticationPrincipal PortalUserPrincipal principal) {
        return ApiResponse.success(
                "로그인 사용자 정보를 조회했습니다.",
                userService.findUser(principal.userId()));
    }

    public record LoginRequest(
            @jakarta.validation.constraints.NotBlank
            @jakarta.validation.constraints.Size(max = 100)
            @io.swagger.v3.oas.annotations.media.Schema(description = "로그인 ID", example = "employee001")
            String loginId,

            @jakarta.validation.constraints.NotBlank
            @jakarta.validation.constraints.Size(max = 256)
            @io.swagger.v3.oas.annotations.media.Schema(
                    description = "비밀번호",
                    example = "StrongPassphrase1!",
                    accessMode = io.swagger.v3.oas.annotations.media.Schema.AccessMode.WRITE_ONLY)
            String password) {
    }

    public record LoginResponse(
            @io.swagger.v3.oas.annotations.media.Schema(description = "인증된 사용자 정보")
            UserView user) {
    }
}
