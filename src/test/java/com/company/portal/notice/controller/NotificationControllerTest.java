package com.company.portal.notice.controller;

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
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.company.portal.common.config.SecurityConfig;
import com.company.portal.common.response.PageResponse;
import com.company.portal.common.security.ApiAccessDeniedHandler;
import com.company.portal.common.security.ApiAuthenticationEntryPoint;
import com.company.portal.notice.dto.NotificationListView;
import com.company.portal.notice.service.NotificationService;
import com.company.portal.user.domain.PortalRole;
import com.company.portal.user.service.PortalUserDetailsService;
import com.company.portal.user.service.PortalUserPrincipal;

@WebMvcTest(NotificationController.class)
@Import({
        SecurityConfig.class,
        ApiAuthenticationEntryPoint.class,
        ApiAccessDeniedHandler.class
})
class NotificationControllerTest {

    private static final UUID USER_ID = UUID.fromString("612c2a43-5664-4a2a-a699-442df7224373");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private NotificationService notificationService;

    @MockitoBean
    private PortalUserDetailsService userDetailsService;

    @Test
    void notificationListRequiresLogin() throws Exception {
        mockMvc.perform(get("/api/v1/me/notifications"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void authenticatedUserCanReadOwnNotificationList() throws Exception {
        var emptyPage = new PageImpl<>(List.of(), PageRequest.of(0, 20), 0);
        var listView = NotificationListView.from(
                PageResponse.from(emptyPage, List.of()),
                3);
        when(notificationService.findMyNotifications(
                org.mockito.ArgumentMatchers.eq(USER_ID),
                org.mockito.ArgumentMatchers.eq(0),
                org.mockito.ArgumentMatchers.eq(20)))
                .thenReturn(listView);

        mockMvc.perform(get("/api/v1/me/notifications")
                        .with(user(new PortalUserPrincipal(
                                USER_ID,
                                "employee001",
                                "unused-password-hash",
                                PortalRole.USER,
                                true))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.unreadCount").value(3));
    }
}
