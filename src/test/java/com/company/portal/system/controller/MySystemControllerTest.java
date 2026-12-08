package com.company.portal.system.controller;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.company.portal.common.config.SecurityConfig;
import com.company.portal.common.security.ApiAccessDeniedHandler;
import com.company.portal.common.security.ApiAuthenticationEntryPoint;
import com.company.portal.menu.service.MenuQueryService;
import com.company.portal.system.dto.MySystemView;
import com.company.portal.user.service.PortalUserDetailsService;
import com.company.portal.user.service.PortalUserPrincipal;
import com.company.portal.user.domain.PortalRole;

@WebMvcTest(MySystemController.class)
@Import({
        SecurityConfig.class,
        ApiAuthenticationEntryPoint.class,
        ApiAccessDeniedHandler.class
})
class MySystemControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MenuQueryService menuQueryService;

    @MockitoBean
    private PortalUserDetailsService userDetailsService;

    @Test
    void returnsSystemsForAuthenticatedUser() throws Exception {
        UUID userId = UUID.randomUUID();
        when(menuQueryService.findUserSystems(userId)).thenReturn(List.of(
                new MySystemView(
                        "DISASTER",
                        "장애모의훈련 포탈",
                        "https://disaster.example.com/",
                        "https://disaster.example.com/",
                        true)));

        mockMvc.perform(get("/api/v1/me/systems")
                        .with(user(new PortalUserPrincipal(
                                userId,
                                "employee001",
                                "unused",
                                PortalRole.USER,
                                true))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].systemId").value("DISASTER"))
                .andExpect(jsonPath("$.data[0].baseUrl")
                        .value("https://disaster.example.com/"));
    }
}
