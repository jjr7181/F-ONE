package com.company.portal.user.service;

import java.nio.charset.StandardCharsets;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.company.portal.user.domain.PortalRole;
import com.company.portal.user.domain.UserCredentialEntity;
import com.company.portal.user.domain.UserEntity;
import com.company.portal.user.domain.UserStatus;
import com.company.portal.user.repository.UserCredentialRepository;
import com.company.portal.user.repository.UserRepository;

@Component
public class BootstrapAdminRunner implements ApplicationRunner {

    private final UserRepository userRepository;
    private final UserCredentialRepository credentialRepository;
    private final PasswordEncoder passwordEncoder;
    private final String loginId;
    private final String password;

    public BootstrapAdminRunner(
            UserRepository userRepository,
            UserCredentialRepository credentialRepository,
            PasswordEncoder passwordEncoder,
            @Value("${portal.bootstrap.admin-login:}") String loginId,
            @Value("${portal.bootstrap.admin-password:}") String password) {
        this.userRepository = userRepository;
        this.credentialRepository = credentialRepository;
        this.passwordEncoder = passwordEncoder;
        this.loginId = loginId;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!StringUtils.hasText(loginId) && !StringUtils.hasText(password)) {
            return;
        }
        if (!StringUtils.hasText(loginId) || !StringUtils.hasText(password)) {
            throw new IllegalStateException(
                    "Both PORTAL_BOOTSTRAP_ADMIN_LOGIN and PORTAL_BOOTSTRAP_ADMIN_PASSWORD are required");
        }
        if (!loginId.matches("^[A-Za-z0-9._-]{3,100}$")
                || password.length() < 12
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException("Bootstrap admin credentials do not meet the password policy");
        }
        if (userRepository.count() > 0) {
            return;
        }

        UserEntity admin = userRepository.saveAndFlush(new UserEntity(
                loginId,
                "Portal Administrator",
                null,
                PortalRole.ADMIN,
                UserStatus.ACTIVE));
        credentialRepository.save(new UserCredentialEntity(
                admin.getUserId(),
                passwordEncoder.encode(password)));
    }
}
