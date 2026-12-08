package com.company.portal.system.service;

import java.net.URI;
import java.util.List;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.company.portal.common.exception.ApiException;
import com.company.portal.common.exception.ErrorCode;
import com.company.portal.system.domain.SystemEntity;
import com.company.portal.system.dto.CreateSystemRequest;
import com.company.portal.system.dto.SystemView;
import com.company.portal.system.dto.UpdateSystemRequest;
import com.company.portal.system.repository.SystemRepository;
import com.company.portal.user.service.AdminActionAuditService;

@Service
public class SystemService {

    private final SystemRepository systemRepository;
    private final AdminActionAuditService auditService;

    public SystemService(SystemRepository systemRepository, AdminActionAuditService auditService) {
        this.systemRepository = systemRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<SystemView> findSystems() {
        return systemRepository.findAll(Sort.by(Sort.Direction.ASC, "systemId"))
                .stream()
                .map(SystemView::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<String> findEnabledSystemIds() {
        return systemRepository.findAllByEnabledTrueOrderBySystemIdAsc()
                .stream()
                .map(SystemEntity::getSystemId)
                .toList();
    }

    @Transactional(readOnly = true)
    public SystemView findSystem(String systemId) {
        return SystemView.from(getSystemEntity(systemId));
    }

    @Transactional
    public SystemView createSystem(CreateSystemRequest request) {
        String baseUrl = normalizeUrl(request.baseUrl());
        String embeddedBaseUrl = normalizeUrl(request.embeddedBaseUrl(), true);
        if (systemRepository.existsById(request.systemId())) {
            throw new ApiException(ErrorCode.SYSTEM_ALREADY_EXISTS);
        }

        SystemEntity system;
        try {
            system = new SystemEntity(
                    request.systemId(),
                    request.systemName(),
                    request.description(),
                    baseUrl,
                    embeddedBaseUrl,
                    null,
                    request.enabled() == null || request.enabled(),
                    request.ssoRequired() == null || request.ssoRequired());
            system.setMenuApiPath(request.menuApiPath());
            system = systemRepository.saveAndFlush(system);
        } catch (DataIntegrityViolationException exception) {
            if (hasConstraint(exception, "PK_TB_SYSTEM")) {
                throw new ApiException(ErrorCode.SYSTEM_ALREADY_EXISTS);
            }
            throw exception;
        }
        return SystemView.from(system);
    }

    @Transactional
    public SystemView updateSystem(String systemId, UpdateSystemRequest request) {
        if (request.systemName() != null && !StringUtils.hasText(request.systemName())) {
            throw new ApiException(ErrorCode.INVALID_REQUEST);
        }
        String baseUrl = request.baseUrl() == null ? null : normalizeUrl(request.baseUrl());
        String embeddedBaseUrl = request.embeddedBaseUrl() == null
                ? null
                : normalizeUrl(request.embeddedBaseUrl(), true);

        SystemEntity system = getSystemEntity(systemId);
        system.update(
                request.systemName(),
                request.description(),
                baseUrl,
                embeddedBaseUrl,
                null,
                request.enabled());
        return SystemView.from(system);
    }

    /**
     * Flips a system from SSO-not-required to SSO-required. Callers (the SSO
     * activation flow) are responsible for verifying the activation conditions
     * (admin role, system state, SSO test proof) before invoking this method;
     * this method only performs the state transition itself.
     */
    @Transactional
    public SystemView markSsoActivated(String systemId) {
        SystemEntity system = getSystemEntity(systemId);
        system.activateSso();
        return SystemView.from(system);
    }

    /**
     * Stores the menu-metadata API path to use for the system's menu synchronization.
     * Used by the SSO activation flow to persist the admin-supplied path before the
     * first real menu sync runs. Callers must have already verified the path with a
     * successful menu-API connection test.
     */
    @Transactional
    public void setMenuApiPath(String systemId, String menuApiPath) {
        SystemEntity system = getSystemEntity(systemId);
        system.setMenuApiPath(menuApiPath);
    }

    @Transactional(readOnly = true)
    public SystemEntity getSystemEntity(String systemId) {
        return systemRepository.findById(systemId)
                .orElseThrow(() -> new ApiException(ErrorCode.SYSTEM_NOT_FOUND));
    }

    @Transactional(readOnly = true)
    public boolean systemExists(String systemId) {
        return systemRepository.existsById(systemId);
    }

    @Transactional(readOnly = true)
    public boolean baseUrlExists(String normalizedKey) {
        return systemRepository.findAll().stream()
                .anyMatch(system -> normalizedKey.equals(SystemUrlKey.of(system.getBaseUrl())));
    }

    private String normalizeUrl(String value) {
        return normalizeUrl(value, false);
    }

    private String normalizeUrl(String value, boolean allowPath) {
        URI uri;
        try {
            uri = URI.create(value);
        } catch (IllegalArgumentException exception) {
            throw new ApiException(ErrorCode.INVALID_SYSTEM_URL);
        }
        String scheme = uri.getScheme();
        if (uri.getHost() == null
                || uri.getRawUserInfo() != null
                || (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme))
                || (!allowPath && uri.getPath() != null && !uri.getPath().isEmpty() && !"/".equals(uri.getPath()))
                || uri.getRawQuery() != null
                || uri.getRawFragment() != null) {
            throw new ApiException(ErrorCode.INVALID_SYSTEM_URL);
        }
        try {
                String path = allowPath && uri.getRawPath() != null && !uri.getRawPath().isEmpty()
                    ? uri.getRawPath() : "/";
                return new URI(uri.getScheme() + "://" + uri.getRawAuthority() + path).toString();
        } catch (java.net.URISyntaxException exception) {
            throw new ApiException(ErrorCode.INVALID_SYSTEM_URL);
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
}
