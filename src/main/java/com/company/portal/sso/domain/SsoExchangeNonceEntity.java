package com.company.portal.sso.domain;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "\"TB_SSO_EXCHANGE_NONCE\"")
public class SsoExchangeNonceEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "\"NONCE_ID\"", nullable = false, updatable = false)
    private UUID nonceId;

    @Column(name = "\"SYSTEM_ID\"", nullable = false, updatable = false, length = 50)
    private String systemId;

    @Column(name = "\"NONCE_HASH\"", nullable = false, updatable = false, length = 64)
    private String nonceHash;

    @Column(name = "\"CREATED_AT\"", nullable = false, updatable = false)
    private Instant createdAt;

    protected SsoExchangeNonceEntity() {
    }

    public SsoExchangeNonceEntity(String systemId, String nonceHash, Instant createdAt) {
        this.systemId = systemId;
        this.nonceHash = nonceHash;
        this.createdAt = createdAt;
    }

    public String getNonceHash() {
        return nonceHash;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
