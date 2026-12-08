package com.company.portal.system.service;

import java.security.MessageDigest;
import java.util.HexFormat;

import com.company.portal.system.dto.SystemIntegrationConfigRequest;
import com.fasterxml.jackson.databind.ObjectMapper;

public final class SystemIntegrationConfigHash {
    private SystemIntegrationConfigHash() {
    }

    public static String calculate(ObjectMapper objectMapper, SystemIntegrationConfigRequest config) {
        try {
            byte[] canonical = objectMapper.writeValueAsBytes(config);
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(canonical));
        } catch (java.security.GeneralSecurityException | com.fasterxml.jackson.core.JsonProcessingException exception) {
            throw new IllegalStateException("Unable to hash application configuration", exception);
        }
    }
}