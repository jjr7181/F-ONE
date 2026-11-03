package com.company.portal.sso.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.net.URI;
import java.time.Instant;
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
import com.company.portal.sso.dto.ExchangeSsoTicketRequest;
import com.company.portal.sso.dto.SsoTicketExchangeView;
import com.company.portal.sso.service.SsoTicketService;
import com.company.portal.user.service.PortalUserDetailsService;

@WebMvcTest(SsoTicketController.class)
@Import({
        SecurityConfig.class,
        ApiAuthenticationEntryPoint.class,
        ApiAccessDeniedHandler.class
})
class SsoTicketControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SsoTicketService ssoTicketService;

    @MockitoBean
    private PortalUserDetailsService userDetailsService;

    @Test
    void exchangeEndpointUsesHmacHeadersInsteadOfSessionAndCsrf() throws Exception {
        ExchangeSsoTicketRequest request =
                new ExchangeSsoTicketRequest("DISASTER", "A".repeat(43));
        when(ssoTicketService.exchange(
                eq(request),
                eq("disaster-key"),
                eq("1793683200"),
                eq("n".repeat(24)),
                eq("f".repeat(64)),
                eq(URI.create("/api/v1/sso/tickets/exchange"))))
                .thenReturn(new SsoTicketExchangeView(
                        UUID.fromString("612c2a43-5664-4a2a-a699-442df7224373"),
                        "Portal User",
                        "DISASTER",
                        "TRAINING_LIST",
                        "downstream-user",
                        "secret",
                        Instant.parse("2026-11-03T00:00:00Z"),
                        Instant.parse("2026-11-03T00:00:10Z")));

        mockMvc.perform(post("/api/v1/sso/tickets/exchange")
                        .header("X-Portal-API-Key", "disaster-key")
                        .header("X-Portal-Timestamp", "1793683200")
                        .header("X-Portal-Nonce", "n".repeat(24))
                        .header("X-Portal-Signature", "f".repeat(64))
                        .contentType("application/json")
                        .content("""
                                {"systemId":"DISASTER","ticket":"AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.externalLoginId").value("downstream-user"));

        verify(ssoTicketService).exchange(
                eq(request),
                eq("disaster-key"),
                eq("1793683200"),
                eq("n".repeat(24)),
                eq("f".repeat(64)),
                eq(URI.create("/api/v1/sso/tickets/exchange")));
    }

    @Test
    void ticketIssuanceRequiresAnAuthenticatedSession() throws Exception {
        mockMvc.perform(post("/api/v1/sso/tickets")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType("application/json")
                        .content("""
                                {"systemId":"DISASTER","menuCode":"TRAINING_LIST"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));
    }
}
