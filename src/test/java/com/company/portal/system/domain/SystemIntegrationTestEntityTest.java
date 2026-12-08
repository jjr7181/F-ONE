package com.company.portal.system.domain;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class SystemIntegrationTestEntityTest {

    @Test
    void proofIsBoundToOwnerConfigurationAndExpiryAndCanBeConsumedOnce() {
        UUID owner = UUID.randomUUID();
        Instant now = Instant.parse("2026-11-24T00:00:00Z");
        SystemIntegrationTestEntity proof = new SystemIntegrationTestEntity(owner, "hash-a", now, now.plusSeconds(600));

        assertTrue(proof.isUsableBy(owner, "hash-a", now.plusSeconds(1)));
        assertFalse(proof.isUsableBy(UUID.randomUUID(), "hash-a", now.plusSeconds(1)));
        assertFalse(proof.isUsableBy(owner, "hash-b", now.plusSeconds(1)));
        assertFalse(proof.isUsableBy(owner, "hash-a", now.plusSeconds(601)));
        proof.consume(now.plusSeconds(2));
        assertFalse(proof.isUsableBy(owner, "hash-a", now.plusSeconds(3)));
    }
}
