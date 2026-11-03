package com.company.portal.common.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Base64;

import org.junit.jupiter.api.Test;

class SecretEncryptorTest {

    private final SecretEncryptor encryptor = new SecretEncryptor(
            Base64.getEncoder().encodeToString(new byte[32]));

    @Test
    void encryptsWithFreshNonceAndDecryptsToOriginalSecret() {
        String secret = "DownstreamAccountSecret!";
        String firstCiphertext = encryptor.encrypt(secret);
        String secondCiphertext = encryptor.encrypt(secret);

        assertNotEquals(secret, firstCiphertext);
        assertNotEquals(firstCiphertext, secondCiphertext);
        assertEquals(secret, encryptor.decrypt(firstCiphertext));
    }

    @Test
    void rejectsTamperedCiphertext() {
        String ciphertext = encryptor.encrypt("secret-value");
        String[] parts = ciphertext.split("\\.");
        String encryptedValue = parts[2];
        char replacement = encryptedValue.charAt(0) == 'A' ? 'B' : 'A';
        String tamperedCiphertext = parts[0] + "." + parts[1] + "."
                + replacement + encryptedValue.substring(1);

        assertThrows(IllegalStateException.class, () -> encryptor.decrypt(tamperedCiphertext));
    }

    @Test
    void rejectsEncryptionKeysWithWrongLength() {
        String shortKey = Base64.getEncoder().encodeToString(new byte[16]);

        assertThrows(IllegalStateException.class, () -> new SecretEncryptor(shortKey));
    }
}
