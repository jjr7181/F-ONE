package com.company.portal.user.controller;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.company.portal.common.config.SecurityConfig;
import com.company.portal.common.security.ApiAccessDeniedHandler;
import com.company.portal.common.security.ApiAuthenticationEntryPoint;
import com.company.portal.user.domain.PortalRole;
import com.company.portal.user.domain.UserStatus;
import com.company.portal.user.dto.UserView;
import com.company.portal.user.service.PortalUserDetailsService;
import com.company.portal.user.service.UserService;

@WebMvcTest(UserController.class)
@Import({
        SecurityConfig.class,
        ApiAuthenticationEntryPoint.class,
        ApiAccessDeniedHandler.class
})
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private PortalUserDetailsService userDetailsService;

    @Test
    void userAdministrationRequiresAdministratorRole() throws Exception {
        mockMvc.perform(get("/api/v1/users"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTHENTICATION_REQUIRED"));

        mockMvc.perform(get("/api/v1/users")
                        .with(user("employee001").authorities(
                                new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
    }

    @Test
    void administratorCanRetrievePagedUserList() throws Exception {
        UUID userId = UUID.randomUUID();
        UserView view = new UserView(
                userId,
                "employee001",
                "홍길동",
                null,
                PortalRole.USER,
                UserStatus.ACTIVE,
                Instant.parse("2026-11-02T05:30:00Z"),
                Instant.parse("2026-11-02T05:30:00Z"));
        when(userService.findUsers(0, 20)).thenReturn(new PageImpl<>(
                List.of(view),
                PageRequest.of(0, 20),
                1));

        mockMvc.perform(get("/api/v1/users")
                        .with(user("admin001").authorities(
                                new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content[0].userId").value(userId.toString()))
                .andExpect(jsonPath("$.data.totalElements").value(1));
    }
}
