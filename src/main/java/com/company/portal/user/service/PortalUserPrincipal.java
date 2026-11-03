package com.company.portal.user.service;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.userdetails.UserDetails;

import com.company.portal.user.domain.PortalRole;

public class PortalUserPrincipal implements UserDetails, CredentialsContainer {

    private final UUID userId;
    private final String loginId;
    private String passwordHash;
    private final PortalRole role;
    private final boolean enabled;

    public PortalUserPrincipal(
            UUID userId,
            String loginId,
            String passwordHash,
            PortalRole role,
            boolean enabled) {
        this.userId = userId;
        this.loginId = loginId;
        this.passwordHash = passwordHash;
        this.role = role;
        this.enabled = enabled;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return loginId;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }

    @Override
    public void eraseCredentials() {
        passwordHash = null;
    }

    public UUID userId() {
        return userId;
    }

    public String loginId() {
        return loginId;
    }

    public PortalRole role() {
        return role;
    }
}
