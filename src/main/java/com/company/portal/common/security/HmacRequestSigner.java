package com.company.portal.common.security;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Clock;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.stereotype.Component;

@Component
public class HmacRequestSigner {

    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final int NONCE_LENGTH = 18;

    private final Clock clock;
    private final SecureRandom secureRandom;

    public HmacRequestSigner() {
        this(Clock.systemUTC(), new SecureRandom());
    }

    HmacRequestSigner(Clock clock, SecureRandom secureRandom) {
        this.clock = clock;
        this.secureRandom = secureRandom;
    }

    public SignatureHeaders sign(
            String apiKeyId,
            String apiSecret,
            String method,
            URI requestUri,
            byte[] body) {
        byte[] nonceBytes = new byte[NONCE_LENGTH];
        secureRandom.nextBytes(nonceBytes);
        String nonce = Base64.getUrlEncoder().withoutPadding().encodeToString(nonceBytes);
        String timestamp = Long.toString(clock.instant().getEpochSecond());
        String signature = signature(
                apiKeyId,
                apiSecret,
                method,
                requestUri,
                body,
                timestamp,
                nonce);
        return new SignatureHeaders(apiKeyId, timestamp, nonce, signature);
    }

    public boolean verify(
            String apiKeyId,
            String apiSecret,
            String method,
            URI requestUri,
            byte[] body,
            String timestamp,
            String nonce,
            String suppliedSignature) {
        if (suppliedSignature == null || !suppliedSignature.matches("^[0-9a-f]{64}$")) {
            return false;
        }
        String expectedSignature = signature(
                apiKeyId,
                apiSecret,
                method,
                requestUri,
                body,
                timestamp,
                nonce);
        return MessageDigest.isEqual(
                expectedSignature.getBytes(StandardCharsets.US_ASCII),
                suppliedSignature.getBytes(StandardCharsets.US_ASCII));
    }

    private String signature(
            String apiKeyId,
            String apiSecret,
            String method,
            URI requestUri,
            byte[] body,
            String timestamp,
            String nonce) {
        try {
            byte[] bodyDigest = MessageDigest.getInstance("SHA-256").digest(body);
            String bodyHash = HexFormat.of().formatHex(bodyDigest);
            String requestTarget = requestUri.getRawPath();
            if (requestUri.getRawQuery() != null) {
                requestTarget += "?" + requestUri.getRawQuery();
            }
            String canonicalRequest = String.join(
                    "\n",
                    method.toUpperCase(Locale.ROOT),
                    requestTarget,
                    apiKeyId,
                    timestamp,
                    nonce,
                    bodyHash);
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(apiSecret.getBytes(StandardCharsets.UTF_8), HMAC_ALGORITHM));
            return HexFormat.of().formatHex(
                    mac.doFinal(canonicalRequest.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Unable to sign system integration request", exception);
        }
    }

    public record SignatureHeaders(String apiKeyId, String timestamp, String nonce, String signature) {
    }
}
