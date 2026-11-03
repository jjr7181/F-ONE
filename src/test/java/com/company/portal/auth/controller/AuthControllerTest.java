package com.company.portal.auth.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;

import com.company.portal.common.config.SecurityConfig;
import com.company.portal.common.security.ApiAccessDeniedHandler;
import com.company.portal.common.security.ApiAuthenticationEntryPoint;
import com.company.portal.user.domain.PortalRole;
import com.company.portal.user.domain.UserStatus;
import com.company.portal.user.dto.UserView;
import com.company.portal.user.service.PortalUserDetailsService;
import com.company.portal.user.service.PortalUserPrincipal;
import com.company.portal.user.service.UserService;

@WebMvcTest(AuthController.class)
@Import({
        SecurityConfig.class,
        ApiAuthenticationEntryPoint.class,
        ApiAccessDeniedHandler.class
})
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthenticationManager authenticationManager;

    @MockitoSpyBean
    private SecurityContextRepository securityContextRepository;

    @MockitoBean
    private SessionRegistry sessionRegistry;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private PortalUserDetailsService userDetailsService;

    @Test
    void loginStoresSessionAuthenticationAndReturnsUserInformation() throws Exception {
        UUID userId = UUID.randomUUID();
        PortalUserPrincipal principal = new PortalUserPrincipal(
                userId,
                "employee001",
                "unused-test-hash",
                PortalRole.USER,
                true);
        Authentication authentication = UsernamePasswordAuthenticationToken.authenticated(
                principal,
                null,
                List.of(new SimpleGrantedAuthority("ROLE_USER")));
        when(authenticationManager.authenticate(any(Authentication.class))).thenReturn(authentication);
        when(userService.findUser(userId)).thenReturn(new UserView(
                userId,
                "employee001",
                "홍길동",
                null,
                PortalRole.USER,
                UserStatus.ACTIVE,
                Instant.parse("2026-11-02T05:30:00Z"),
                Instant.parse("2026-11-02T05:30:00Z")));

        mockMvc.perform(post("/api/v1/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"loginId":"employee001","password":"StrongPassphrase1!"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.user.userId").value(userId.toString()))
                .andExpect(jsonPath("$.data.user.loginId").value("employee001"));

        verify(securityContextRepository).saveContext(any(), any(), any());
        verify(sessionRegistry).registerNewSession(any(String.class), eq(principal));
    }

    @Test
    void loginRejectsPasswordsBeyondBcryptInputLimit() throws Exception {
        String overlongPassword = "a".repeat(73);

        mockMvc.perform(post("/api/v1/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"loginId":"employee001","password":"%s"}
                                """.formatted(overlongPassword)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTHENTICATION_FAILED"));
    }
}
