package com.company.portal.permission.controller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.company.portal.common.config.SecurityConfig;
import com.company.portal.common.security.ApiAccessDeniedHandler;
import com.company.portal.common.security.ApiAuthenticationEntryPoint;
import com.company.portal.permission.domain.MenuAuthRequestStatus;
import com.company.portal.permission.service.MenuPermissionService;
import com.company.portal.user.service.PortalUserDetailsService;

@WebMvcTest(AdminMenuPermissionController.class)
@Import({
        SecurityConfig.class,
        ApiAuthenticationEntryPoint.class,
        ApiAccessDeniedHandler.class
})
class AdminMenuPermissionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MenuPermissionService permissionService;

    @MockitoBean
    private PortalUserDetailsService userDetailsService;

    @Test
    void menuRequestQueueRequiresAdministratorRole() throws Exception {
        mockMvc.perform(get("/api/v1/admin/menu-requests")
                        .with(user("employee001").roles("USER")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
    }

    @Test
    void administratorCanListPendingRequests() throws Exception {
        when(permissionService.findAdminRequests(MenuAuthRequestStatus.PENDING, 0, 20))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 20), 0));

        mockMvc.perform(get("/api/v1/admin/menu-requests")
                        .with(user("admin001").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.totalElements").value(0));

        verify(permissionService).findAdminRequests(MenuAuthRequestStatus.PENDING, 0, 20);
    }
}
