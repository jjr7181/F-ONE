package com.company.portal.sso.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.net.URI;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.company.portal.common.exception.ApiException;
import com.company.portal.common.exception.ErrorCode;
import com.company.portal.system.service.SafeExternalHttpClient;
import com.fasterxml.jackson.databind.ObjectMapper;

class ExternalLoginHandoffClientTest {

    private static final String SECRET = "local-integration-key-12345678901234567890";
    private final SafeExternalHttpClient httpClient = org.mockito.Mockito.mock(SafeExternalHttpClient.class);
    private final ExternalLoginHandoffClient client =
            new ExternalLoginHandoffClient(httpClient, new ObjectMapper(), SECRET);

    @Test
    void postsAuthenticatedLoginRequestAndValidatesTheHandoffResponse() throws Exception {
        when(httpClient.postJson(
                eq(URI.create("https://external.example/api/auth/f-one/login")),
                eq(Map.of("X-FONE-Integration-Key", SECRET)),
                any())).thenReturn(new SafeExternalHttpClient.Response(
                        200,
                        Map.of(),
                        """
                        {"success":true,"data":{"handoffCode":"AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA","consumePath":"/sso/consume"}}
                        """));

        assertEquals(
                "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA",
                client.request("https://external.example", "1180540", "HOME"));
    }

    @Test
    void failsClosedWhenTheKeyIsMissingOrTheResponseIsMalformed() throws Exception {
        var unconfigured = new ExternalLoginHandoffClient(httpClient, new ObjectMapper(), "");
        assertEquals(ErrorCode.SSO_HANDOFF_NOT_CONFIGURED,
                assertThrows(ApiException.class,
                        () -> unconfigured.request("https://external.example", "1180540", "HOME"))
                        .errorCode());
        verify(httpClient, never()).postJson(any(), any(), any());

        when(httpClient.postJson(any(), any(), any())).thenReturn(
                new SafeExternalHttpClient.Response(
                        200, Map.of(), """
                        {"success":true,"data":{"handoffCode":"short","consumePath":"/wrong"}}
                        """));
        assertEquals(ErrorCode.SSO_HANDOFF_FAILED,
                assertThrows(ApiException.class,
                        () -> client.request("https://external.example", "1180540", "HOME"))
                        .errorCode());
    }
}
