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

@Service
public class SystemService {

    private final SystemRepository systemRepository;

    public SystemService(SystemRepository systemRepository) {
        this.systemRepository = systemRepository;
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
        validateUrls(request.baseUrl(), request.embeddedBaseUrl(), request.authApiUrl());
        if (systemRepository.existsById(request.systemId())) {
            throw new ApiException(ErrorCode.SYSTEM_ALREADY_EXISTS);
        }

        SystemEntity system;
        try {
            system = systemRepository.saveAndFlush(new SystemEntity(
                    request.systemId(),
                    request.systemName(),
                    request.description(),
                    request.baseUrl(),
                    request.embeddedBaseUrl(),
                    request.authApiUrl(),
                    request.enabled() == null || request.enabled()));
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
        if (request.baseUrl() != null) {
            validateUrl(request.baseUrl());
        }
        if (request.embeddedBaseUrl() != null) {
            validateUrl(request.embeddedBaseUrl());
        }
        if (request.authApiUrl() != null) {
            validateUrl(request.authApiUrl());
        }

        SystemEntity system = getSystemEntity(systemId);
        system.update(
                request.systemName(),
                request.description(),
                request.baseUrl(),
                request.embeddedBaseUrl(),
                request.authApiUrl(),
                request.enabled());
        return SystemView.from(system);
    }

    @Transactional(readOnly = true)
    public SystemEntity getSystemEntity(String systemId) {
        return systemRepository.findById(systemId)
                .orElseThrow(() -> new ApiException(ErrorCode.SYSTEM_NOT_FOUND));
    }

    private void validateUrls(String... urls) {
        for (String url : urls) {
            validateUrl(url);
        }
    }

    private void validateUrl(String value) {
        URI uri;
        try {
            uri = URI.create(value);
        } catch (IllegalArgumentException exception) {
            throw new ApiException(ErrorCode.INVALID_SYSTEM_URL);
        }
        String scheme = uri.getScheme();
        if (uri.getHost() == null
                || uri.getRawUserInfo() != null
                || (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme))) {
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
