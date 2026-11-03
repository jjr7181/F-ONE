package com.company.portal.system.service;

import java.util.List;
import java.util.UUID;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.company.portal.common.exception.ApiException;
import com.company.portal.common.exception.ErrorCode;
import com.company.portal.common.security.SecretEncryptor;
import com.company.portal.system.domain.SystemEntity;
import com.company.portal.system.domain.UserSystemAccountEntity;
import com.company.portal.system.dto.SaveUserSystemAccountRequest;
import com.company.portal.system.dto.UserSystemAccountView;
import com.company.portal.system.repository.UserSystemAccountRepository;

@Service
public class UserSystemAccountService {

    private final UserSystemAccountRepository accountRepository;
    private final SystemService systemService;
    private final SecretEncryptor secretEncryptor;

    public UserSystemAccountService(
            UserSystemAccountRepository accountRepository,
            SystemService systemService,
            SecretEncryptor secretEncryptor) {
        this.accountRepository = accountRepository;
        this.systemService = systemService;
        this.secretEncryptor = secretEncryptor;
    }

    @Transactional(readOnly = true)
    public List<UserSystemAccountView> findAccounts(UUID userId) {
        return accountRepository.findAllByUserIdOrderBySystemIdAsc(userId)
                .stream()
                .map(UserSystemAccountView::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public void requireAccountConfigured(UUID userId, String systemId) {
        if (accountRepository.findByUserIdAndSystemId(userId, systemId).isEmpty()) {
            throw new ApiException(ErrorCode.SYSTEM_ACCOUNT_NOT_CONFIGURED);
        }
    }

    @Transactional(readOnly = true)
    public ExchangeAccountCredential getExchangeCredential(UUID userId, String systemId) {
        UserSystemAccountEntity account = accountRepository.findByUserIdAndSystemId(userId, systemId)
                .orElseThrow(() -> new ApiException(ErrorCode.SYSTEM_ACCOUNT_NOT_CONFIGURED));
        String secret;
        try {
            secret = secretEncryptor.decrypt(account.getEncryptedSecret());
        } catch (IllegalStateException exception) {
            throw new ApiException(ErrorCode.SYSTEM_ACCOUNT_SECRET_INVALID);
        }
        return new ExchangeAccountCredential(account.getExternalLoginId(), secret);
    }

    @Transactional
    public UserSystemAccountView saveAccount(
            UUID userId,
            String systemId,
            SaveUserSystemAccountRequest request) {
        SystemEntity system = systemService.getSystemEntity(systemId);
        if (!system.isEnabled()) {
            throw new ApiException(ErrorCode.SYSTEM_DISABLED);
        }
        String encryptedSecret = secretEncryptor.encrypt(request.secret());
        var existing = accountRepository.findByUserIdAndSystemId(userId, systemId);
        if (existing.isPresent()) {
            UserSystemAccountEntity account = existing.get();
            account.update(request.externalLoginId(), encryptedSecret);
            return UserSystemAccountView.from(account);
        }

        try {
            UserSystemAccountEntity account = accountRepository.saveAndFlush(
                    new UserSystemAccountEntity(
                            userId,
                            systemId,
                            request.externalLoginId(),
                            encryptedSecret));
            return UserSystemAccountView.from(account);
        } catch (DataIntegrityViolationException exception) {
            if (hasConstraint(exception, "UK_TB_USER_SYSTEM_ACCOUNT_USER_SYSTEM")) {
                throw new ApiException(ErrorCode.SYSTEM_ACCOUNT_CONFLICT);
            }
            throw exception;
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

    public record ExchangeAccountCredential(String externalLoginId, String secret) {
    }
}
