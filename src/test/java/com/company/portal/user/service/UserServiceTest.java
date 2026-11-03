package com.company.portal.user.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.company.portal.common.exception.ApiException;
import com.company.portal.common.exception.ErrorCode;
import com.company.portal.user.domain.PortalRole;
import com.company.portal.user.domain.UserEntity;
import com.company.portal.user.domain.UserStatus;
import com.company.portal.user.dto.CreateUserRequest;
import com.company.portal.user.dto.UpdateUserRequest;
import com.company.portal.user.repository.UserCredentialRepository;
import com.company.portal.user.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserCredentialRepository credentialRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private SessionRegistry sessionRegistry;

    @InjectMocks
    private UserService userService;

    @Test
    void duplicateLoginIdIsRejectedBeforePersistingCredentials() {
        when(userRepository.existsByLoginId("employee001")).thenReturn(true);

        ApiException exception = assertThrows(
                ApiException.class,
                () -> userService.createUser(new CreateUserRequest(
                        "employee001",
                        "홍길동",
                        null,
                        "StrongPassphrase1!",
                        null)));

        assertEquals(ErrorCode.DUPLICATE_LOGIN_ID, exception.errorCode());
        verify(userRepository, never()).saveAndFlush(org.mockito.ArgumentMatchers.any());
        verify(credentialRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void lastActiveAdministratorCannotBeDemotedOrDisabled() {
        UUID userId = UUID.randomUUID();
        UserEntity admin = new UserEntity(
                "admin001",
                "Portal Administrator",
                null,
                PortalRole.ADMIN,
                UserStatus.ACTIVE);
        when(userRepository.findByRoleAndStatusForUpdate(PortalRole.ADMIN, UserStatus.ACTIVE))
                .thenReturn(List.of(admin));
        when(userRepository.findByIdForUpdate(userId)).thenReturn(Optional.of(admin));

        ApiException exception = assertThrows(
                ApiException.class,
                () -> userService.updateUser(
                        userId,
                        new UpdateUserRequest(null, null, PortalRole.USER, null)));

        assertEquals(ErrorCode.LAST_ADMIN_REQUIRED, exception.errorCode());
        verify(sessionRegistry, never()).getAllPrincipals();
    }
}
