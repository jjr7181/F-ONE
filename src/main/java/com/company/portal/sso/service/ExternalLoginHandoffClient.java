package com.company.portal.sso.service;

import java.net.URI;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.company.portal.common.exception.ApiException;
import com.company.portal.common.exception.ErrorCode;
import com.company.portal.sso.dto.ExternalLoginHandoffRequest;
import com.company.portal.system.service.SafeExternalHttpClient;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@Component
public class ExternalLoginHandoffClient {

    private static final String LOGIN_PATH = "/api/auth/f-one/login";
    private static final String CONSUME_PATH = "/sso/consume";

    private final SafeExternalHttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final String integrationSecret;

    public ExternalLoginHandoffClient(
            SafeExternalHttpClient httpClient,
            ObjectMapper objectMapper,
            @Value("${portal.sso.handoff.shared-secret:}") String integrationSecret) {
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
        this.integrationSecret = integrationSecret;
    }

    public String request(String baseUrl, String employeeNo, String menuCode) {
        if (integrationSecret == null || integrationSecret.length() < 32) {
            throw new ApiException(ErrorCode.SSO_HANDOFF_NOT_CONFIGURED);
        }

        try {
            URI apiUri = URI.create(baseUrl).resolve(LOGIN_PATH);
            ExternalLoginHandoffRequest login =
                    new ExternalLoginHandoffRequest(employeeNo, menuCode);
            String body = objectMapper.writeValueAsString(login);
            SafeExternalHttpClient.Response response = httpClient.postJson(
                    apiUri,
                    Map.of("X-FONE-Integration-Key", integrationSecret),
                    body);
            if (response.status() < 200 || response.status() >= 300) {
                throw new ApiException(ErrorCode.SSO_HANDOFF_FAILED);
            }

            JsonNode root = objectMapper.readTree(response.body());
            JsonNode data = root.path("data");
            if (!root.path("success").asBoolean(false)
                    || !data.path("consumePath").asText().equals(CONSUME_PATH)) {
                throw new ApiException(ErrorCode.SSO_HANDOFF_FAILED);
            }
            String code = data.path("handoffCode").asText();
            if (!code.matches("^[A-Za-z0-9_-]{43}$")) {
                throw new ApiException(ErrorCode.SSO_HANDOFF_FAILED);
            }
            return code;
        } catch (ApiException exception) {
            throw exception;
        } catch (java.io.IOException | IllegalArgumentException exception) {
            throw new ApiException(ErrorCode.SSO_HANDOFF_FAILED);
        }
    }
}
