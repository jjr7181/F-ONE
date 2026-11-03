package com.company.portal.system.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.company.portal.system.domain.SystemIntegrationCredentialEntity;

public interface SystemIntegrationCredentialRepository
        extends JpaRepository<SystemIntegrationCredentialEntity, String> {
}
