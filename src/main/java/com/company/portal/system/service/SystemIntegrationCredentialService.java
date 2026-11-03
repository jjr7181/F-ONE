package com.company.portal.system.service;

import java.nio.charset.StandardCharsets;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.company.portal.common.exception.ApiException;
import com.company.portal.common.exception.ErrorCode;
import com.company.portal.common.security.SecretEncryptor;
import com.company.portal.system.domain.SystemIntegrationCredentialEntity;
import com.company.portal.system.dto.SaveSystemIntegrationCredentialRequest;
import com.company.portal.system.dto.SystemIntegrationCredentialView;
import com.company.portal.system.repository.SystemIntegrationCredentialRepository;

@Service
public class SystemIntegrationCredentialService {

    private final SystemIntegrationCredentialRepository credentialRepository;
    private final SystemService systemService;
    private final SecretEncryptor secretEncryptor;

    public SystemIntegrationCredentialService(
            SystemIntegrationCredentialRepository credentialRepository,
            SystemService systemService,
            SecretEncryptor secretEncryptor) {
        this.credentialRepository = credentialRepository;
        this.systemService = systemService;
        this.secretEncryptor = secretEncryptor;
    }

    @Transactional(readOnly = true)
    public SystemIntegrationCredentialView findCredential(String systemId) {
        return SystemIntegrationCredentialView.from(getCredentialEntity(systemId));
    }

    @Transactional
    public SystemIntegrationCredentialView saveCredential(
            String systemId,
            SaveSystemIntegrationCredentialRequest request) {
        systemService.getSystemEntity(systemId);
        if (request.apiSecret().getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new ApiException(ErrorCode.INVALID_REQUEST);
        }

        String encryptedSecret = secretEncryptor.encrypt(request.apiSecret());
        SystemIntegrationCredentialEntity credential = credentialRepository.findById(systemId)
                .map(existing -> {
                    existing.update(request.apiKeyId(), encryptedSecret);
                    return existing;
                })
                .orElseGet(() -> new SystemIntegrationCredentialEntity(
                        systemId,
                        request.apiKeyId(),
                        encryptedSecret));
        return SystemIntegrationCredentialView.from(credentialRepository.save(credential));
    }

    @Transactional(readOnly = true)
    public SigningCredential getSigningCredential(String systemId) {
        SystemIntegrationCredentialEntity credential = getCredentialEntity(systemId);
        String decryptedSecret;
        try {
            decryptedSecret = secretEncryptor.decrypt(credential.getEncryptedApiSecret());
        } catch (IllegalStateException exception) {
            throw new ApiException(ErrorCode.INTEGRATION_CREDENTIAL_INVALID);
        }
        return new SigningCredential(
                credential.getApiKeyId(),
                decryptedSecret);
    }

    private SystemIntegrationCredentialEntity getCredentialEntity(String systemId) {
        return credentialRepository.findById(systemId)
                .orElseThrow(() -> new ApiException(ErrorCode.INTEGRATION_CREDENTIAL_NOT_FOUND));
    }

    public static final class SigningCredential {

        private final String apiKeyId;
        private final String apiSecret;

        private SigningCredential(String apiKeyId, String apiSecret) {
            this.apiKeyId = apiKeyId;
            this.apiSecret = apiSecret;
        }

        public String apiKeyId() {
            return apiKeyId;
        }

        public String apiSecret() {
            return apiSecret;
        }
    }
}
