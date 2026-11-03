package com.company.portal.sso.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HexFormat;

import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataIntegrityViolationException;

import com.company.portal.common.exception.ApiException;
import com.company.portal.common.exception.ErrorCode;
import com.company.portal.sso.domain.SsoExchangeNonceEntity;
import com.company.portal.sso.repository.SsoExchangeNonceRepository;

class SsoRequestNonceServiceTest {

    private static final Instant NOW = Instant.parse("2026-11-03T00:00:00Z");
    private static final String SYSTEM_ID = "DISASTER";
    private static final String NONCE = "a".repeat(24);

    private final SsoExchangeNonceRepository repository = mock(SsoExchangeNonceRepository.class);
    private final SsoRequestNonceService service = new SsoRequestNonceService(
            repository,
            Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void storesOnlyNonceHash() throws Exception {
        service.record(SYSTEM_ID, NONCE);

        ArgumentCaptor<SsoExchangeNonceEntity> nonceCaptor =
                ArgumentCaptor.forClass(SsoExchangeNonceEntity.class);
        verify(repository).saveAndFlush(nonceCaptor.capture());
        assertEquals(
                HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                        .digest(NONCE.getBytes(StandardCharsets.US_ASCII))),
                nonceCaptor.getValue().getNonceHash());
        assertEquals(NOW, nonceCaptor.getValue().getCreatedAt());
    }

    @Test
    void reportsAReusedNonce() {
        ConstraintViolationException constraintViolation = new ConstraintViolationException(
                "duplicate nonce",
                null,
                "UK_TB_SSO_EXCHANGE_NONCE_SYSTEM_HASH");
        when(repository.saveAndFlush(any(SsoExchangeNonceEntity.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate nonce", constraintViolation));

        ApiException exception = assertThrows(
                ApiException.class,
                () -> service.record(SYSTEM_ID, NONCE));

        assertEquals(ErrorCode.SSO_REQUEST_REPLAYED, exception.errorCode());
    }
}
