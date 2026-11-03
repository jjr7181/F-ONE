package com.company.portal.sso.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.util.HexFormat;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.company.portal.common.exception.ApiException;
import com.company.portal.common.exception.ErrorCode;
import com.company.portal.sso.domain.SsoExchangeNonceEntity;
import com.company.portal.sso.repository.SsoExchangeNonceRepository;

@Service
public class SsoRequestNonceService {

    private final SsoExchangeNonceRepository nonceRepository;
    private final Clock clock;

    public SsoRequestNonceService(SsoExchangeNonceRepository nonceRepository, Clock clock) {
        this.nonceRepository = nonceRepository;
        this.clock = clock;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(String systemId, String nonce) {
        try {
            nonceRepository.saveAndFlush(new SsoExchangeNonceEntity(
                    systemId,
                    sha256Hex(nonce.getBytes(StandardCharsets.US_ASCII)),
                    clock.instant()));
        } catch (DataIntegrityViolationException exception) {
            if (hasConstraint(exception, "UK_TB_SSO_EXCHANGE_NONCE_SYSTEM_HASH")) {
                throw new ApiException(ErrorCode.SSO_REQUEST_REPLAYED);
            }
            throw exception;
        }
    }

    private String sha256Hex(byte[] value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }

    private boolean hasConstraint(Throwable exception, String constraintName) {
        Throwable cause = exception;
        while (cause != null) {
            if (cause instanceof ConstraintViolationException violation
                    && constraintName.equals(violation.getConstraintName())) {
                return true;
            }
            cause = cause.getCause();
        }
        return false;
    }
}
