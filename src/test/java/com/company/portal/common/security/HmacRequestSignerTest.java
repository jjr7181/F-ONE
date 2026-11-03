package com.company.portal.common.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HexFormat;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.Test;

class HmacRequestSignerTest {

    @Test
    void signsMethodPathKeyTimestampNonceAndBodyHash() throws Exception {
        Clock clock = Clock.fixed(Instant.parse("2026-11-02T05:30:00Z"), ZoneOffset.UTC);
        HmacRequestSigner signer = new HmacRequestSigner(clock, new SecureRandom());
        String apiKeyId = "portal-sync-prod";
        String apiSecret = "0123456789abcdef0123456789abcdef";
        URI requestUri = URI.create("https://system.example.com/api/portal/menus?lang=ko");
        byte[] body = new byte[0];

        HmacRequestSigner.SignatureHeaders headers = signer.sign(
                apiKeyId,
                apiSecret,
                "GET",
                requestUri,
                body);

        String bodyHash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(body));
        String canonicalRequest = String.join(
                "\n",
                "GET",
                "/api/portal/menus?lang=ko",
                apiKeyId,
                "1793597400",
                headers.nonce(),
                bodyHash);
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(apiSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));

        assertEquals("1793597400", headers.timestamp());
        assertEquals(24, headers.nonce().length());
        assertEquals(
                HexFormat.of().formatHex(mac.doFinal(canonicalRequest.getBytes(StandardCharsets.UTF_8))),
                headers.signature());
        assertEquals(64, headers.signature().length());
        assertTrue(signer.verify(
                apiKeyId,
                apiSecret,
                "GET",
                requestUri,
                body,
                headers.timestamp(),
                headers.nonce(),
                headers.signature()));
        assertFalse(signer.verify(
                apiKeyId,
                apiSecret,
                "GET",
                requestUri,
                "tampered".getBytes(StandardCharsets.UTF_8),
                headers.timestamp(),
                headers.nonce(),
                headers.signature()));

        HmacRequestSigner.SignatureHeaders secondHeaders = signer.sign(
                apiKeyId,
                apiSecret,
                "GET",
                requestUri,
                body);
        assertNotEquals(headers.nonce(), secondHeaders.nonce());
    }
}
