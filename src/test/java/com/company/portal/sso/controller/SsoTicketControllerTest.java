package com.company.portal.sso.controller;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.mock;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
import com.company.portal.sso.dto.MenuAccessRequest;
import com.company.portal.sso.dto.MenuAccessView;
import com.company.portal.sso.service.SsoTicketService;
import com.company.portal.system.service.ExternalIntegrationNetworkPolicy;
import com.company.portal.user.domain.PortalRole;
import com.company.portal.user.service.PortalUserDetailsService;
import com.company.portal.user.service.PortalUserPrincipal;

@WebMvcTest(SsoTicketController.class)
@Import({
        SecurityConfig.class,
        ApiAuthenticationEntryPoint.class,
        ApiAccessDeniedHandler.class,
        ExternalIntegrationNetworkPolicy.class
})
class SsoTicketControllerTest {

    private static final UUID USER_ID = UUID.fromString("612c2a43-5664-4a2a-a699-442df7224373");
    private static final PortalUserPrincipal PRINCIPAL =
            new PortalUserPrincipal(USER_ID, "user", "hash", PortalRole.USER, true);
    private static final String CONFIG_JSON = """
            {"systemId":"DISASTER","systemName":"Disaster","baseUrl":"https://example.com",
             "embeddedBaseUrl":"https://example.com/embed","menuApiPath":"/api/menus"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SsoTicketService ssoTicketService;

    @MockitoBean
    private PortalUserDetailsService userDetailsService;

    @Test
    void menuAccessVerificationRequiresAuthenticationAndCsrf() throws Exception {
        String requestBody = """
                {"systemId":"DUMMY_EXTERNAL","menuCode":"TRAINING_LIST"}
                """;
        mockMvc.perform(post("/api/v1/sso/tickets/menu-access").with(csrf())
                        .contentType("application/json").content(requestBody))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/sso/tickets/menu-access").with(user(PRINCIPAL))
                        .contentType("application/json").content(requestBody))
                .andExpect(status().isForbidden());
        MenuAccessRequest request =
                new MenuAccessRequest("DUMMY_EXTERNAL", "TRAINING_LIST");
        when(ssoTicketService.verifyMenuAccess(USER_ID, request)).thenReturn(
                new MenuAccessView("DUMMY_EXTERNAL", "TRAINING_LIST", "https://dummy.example.com/training"));
        mockMvc.perform(post("/api/v1/sso/tickets/menu-access").with(user(PRINCIPAL)).with(csrf())
                        .contentType("application/json").content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.targetUrl").value("https://dummy.example.com/training"));
        verify(ssoTicketService).verifyMenuAccess(USER_ID, request);
    }
}
