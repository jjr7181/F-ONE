package com.company.portal.user.service;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.company.portal.common.exception.ApiException;
import com.company.portal.common.exception.ErrorCode;
import com.company.portal.user.domain.PortalRole;
import com.company.portal.user.domain.UserCredentialEntity;
import com.company.portal.user.domain.UserEntity;
import com.company.portal.user.domain.UserStatus;
import com.company.portal.user.dto.CreateUserRequest;
import com.company.portal.user.dto.ChangeMyPasswordRequest;
import com.company.portal.user.dto.UpdateUserRequest;
import com.company.portal.user.dto.UserView;
import com.company.portal.user.repository.UserCredentialRepository;
import com.company.portal.user.repository.UserRepository;

import org.hibernate.exception.ConstraintViolationException;

@Service
public class UserService {

    private static final int BCRYPT_MAX_PASSWORD_BYTES = 72;

    private final UserRepository userRepository;
    private final UserCredentialRepository credentialRepository;
    private final PasswordEncoder passwordEncoder;
    private final SessionRegistry sessionRegistry;
    private final AdminActionAuditService auditService;

    public UserService(
            UserRepository userRepository,
            UserCredentialRepository credentialRepository,
            PasswordEncoder passwordEncoder,
            SessionRegistry sessionRegistry,
            AdminActionAuditService auditService) {
        this.userRepository = userRepository;
        this.credentialRepository = credentialRepository;
        this.passwordEncoder = passwordEncoder;
        this.sessionRegistry = sessionRegistry;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public Page<UserView> findUsers(int page, int size) {
        Page<UserEntity> users = userRepository.findAll(
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));
        return users.map(UserView::from);
    }

    @Transactional(readOnly = true)
    public UserView findUser(UUID userId) {
        return UserView.from(getUserEntity(userId));
    }

    @Transactional
    public UserView createUser(CreateUserRequest request) {
        if (userRepository.existsByLoginId(request.loginId())) {
            throw new ApiException(ErrorCode.DUPLICATE_LOGIN_ID);
        }
        validatePasswordByteLength(request.initialPassword());

        UserEntity user;
        try {
            user = userRepository.saveAndFlush(new UserEntity(
                    request.loginId(),
                    request.displayName(),
                    request.email(),
                    request.role() == null ? PortalRole.USER : request.role(),
                    UserStatus.ACTIVE));
        } catch (DataIntegrityViolationException exception) {
            if (isLoginIdConstraintViolation(exception)) {
                throw new ApiException(ErrorCode.DUPLICATE_LOGIN_ID);
            }
            throw exception;
        }
        credentialRepository.save(new UserCredentialEntity(
                user.getUserId(),
                passwordEncoder.encode(request.initialPassword())));
        return UserView.from(user);
    }

    @Transactional
    public UserView updateUser(UUID userId, UpdateUserRequest request) {
        List<UserEntity> activeAdmins = userRepository.findByRoleAndStatusForUpdate(
                PortalRole.ADMIN,
                UserStatus.ACTIVE);
        UserEntity user = userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND));
        PortalRole nextRole = request.role() == null ? user.getRole() : request.role();
        UserStatus nextStatus = request.status() == null ? user.getStatus() : request.status();

        boolean removingActiveAdmin = user.getRole() == PortalRole.ADMIN
                && user.getStatus() == UserStatus.ACTIVE
                && (nextRole != PortalRole.ADMIN || nextStatus != UserStatus.ACTIVE);
        if (removingActiveAdmin && activeAdmins.size() <= 1) {
            throw new ApiException(ErrorCode.LAST_ADMIN_REQUIRED);
        }

        boolean permissionsChanged = nextRole != user.getRole() || nextStatus != user.getStatus();
        user.update(request.displayName(), request.email(), request.role(), request.status());
        if (permissionsChanged) {
            expireSessionsAfterCommit(userId);
        }
        return UserView.from(user);
    }

    /**
     * 관리자가 초기화할 때 항상 동일하게 부여하는 고정 임시 비밀번호.
     * 사용자는 재설정 직후 반드시 본인 비밀번호로 다시 변경해야 한다.
     */
    static final String FIXED_TEMPORARY_PASSWORD = "hlihli1!";

    @Transactional
    public String resetPassword(UUID adminUserId, UUID userId) {
        userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND));
        UserCredentialEntity credential = credentialRepository.findByUserId(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND));
        credential.changePassword(passwordEncoder.encode(FIXED_TEMPORARY_PASSWORD));
        expireSessionsAfterCommit(userId);
        auditService.record(adminUserId, "USER", userId.toString(), "PASSWORD_RESET");
        return FIXED_TEMPORARY_PASSWORD;
    }

    @Transactional
    public void deactivateUser(UUID adminUserId, UUID targetUserId) {
        if (adminUserId.equals(targetUserId)) {
            throw new ApiException(ErrorCode.INVALID_REQUEST);
        }
        updateUser(targetUserId, new UpdateUserRequest(null, null, null, UserStatus.INACTIVE));
        auditService.record(adminUserId, "USER", targetUserId.toString(), "USER_DEACTIVATED");
    }

    @Transactional
    public void changePassword(UUID userId, ChangeMyPasswordRequest request) {
        validatePasswordByteLength(request.newPassword());
        if (request.currentPassword().equals(request.newPassword())) {
            throw new ApiException(ErrorCode.INVALID_REQUEST);
        }
        UserCredentialEntity credential = credentialRepository.findByUserId(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND));
        if (!passwordEncoder.matches(request.currentPassword(), credential.getPasswordHash())) {
            throw new ApiException(ErrorCode.AUTHENTICATION_FAILED);
        }
        credential.changePassword(passwordEncoder.encode(request.newPassword()));
        expireSessionsAfterCommit(userId);
    }

    @Transactional(readOnly = true)
    public UserEntity getUserEntity(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND));
    }

    private void validatePasswordByteLength(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_PASSWORD_BYTES) {
            throw new ApiException(ErrorCode.INVALID_REQUEST);
        }
    }

    private boolean isLoginIdConstraintViolation(Throwable exception) {
        Throwable cause = exception;
        while (cause != null) {
            if (cause instanceof ConstraintViolationException violation
                    && "UK_TB_USER_LOGIN_ID".equals(violation.getConstraintName())) {
                return true;
            }
            cause = cause.getCause();
        }
        return false;
    }

    private void expireSessionsAfterCommit(UUID userId) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                expireSessions(userId);
            }
        });
    }

    private void expireSessions(UUID userId) {
        sessionRegistry.getAllPrincipals().stream()
                .filter(PortalUserPrincipal.class::isInstance)
                .map(PortalUserPrincipal.class::cast)
                .filter(principal -> principal.userId().equals(userId))
                .flatMap(principal -> sessionRegistry.getAllSessions(principal, false).stream())
                .forEach(SessionInformation::expireNow);
    }
}
