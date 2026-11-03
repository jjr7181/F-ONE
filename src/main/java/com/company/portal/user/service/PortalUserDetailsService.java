package com.company.portal.user.service;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.company.portal.user.domain.UserCredentialEntity;
import com.company.portal.user.domain.UserEntity;
import com.company.portal.user.domain.UserStatus;
import com.company.portal.user.repository.UserCredentialRepository;
import com.company.portal.user.repository.UserRepository;

@Service
public class PortalUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;
    private final UserCredentialRepository credentialRepository;

    public PortalUserDetailsService(
            UserRepository userRepository,
            UserCredentialRepository credentialRepository) {
        this.userRepository = userRepository;
        this.credentialRepository = credentialRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String loginId) throws UsernameNotFoundException {
        UserEntity user = userRepository.findByLoginId(loginId)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        UserCredentialEntity credential = credentialRepository.findByUserId(user.getUserId())
                .orElseThrow(() -> new UsernameNotFoundException("User credential not found"));

        return new PortalUserPrincipal(
                user.getUserId(),
                user.getLoginId(),
                credential.getPasswordHash(),
                user.getRole(),
                user.getStatus() == UserStatus.ACTIVE);
    }
}
