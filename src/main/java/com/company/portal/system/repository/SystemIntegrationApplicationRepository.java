package com.company.portal.system.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;

import com.company.portal.system.domain.SystemIntegrationApplicationEntity;
import com.company.portal.system.domain.SystemIntegrationApplicationStatus;

import jakarta.persistence.LockModeType;

public interface SystemIntegrationApplicationRepository extends JpaRepository<SystemIntegrationApplicationEntity, UUID> {

    long countByStatus(SystemIntegrationApplicationStatus status);

    long countByApplicantUserId(UUID applicantUserId);

    long countByApplicantUserIdAndStatus(
            UUID applicantUserId,
            SystemIntegrationApplicationStatus status);

    Page<SystemIntegrationApplicationEntity> findAllByApplicantUserIdOrderBySubmittedAtDesc(UUID applicantUserId, Pageable pageable);

    Page<SystemIntegrationApplicationEntity> findAllByStatusOrderBySubmittedAtAsc(SystemIntegrationApplicationStatus status, Pageable pageable);

    boolean existsBySystemId(String systemId);

    java.util.List<SystemIntegrationApplicationEntity> findAllByStatus(SystemIntegrationApplicationStatus status);

    boolean existsBySystemIdAndStatus(String systemId, SystemIntegrationApplicationStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select application from SystemIntegrationApplicationEntity application where application.applicationId = :applicationId")
    Optional<SystemIntegrationApplicationEntity> findByIdForUpdate(@Param("applicationId") UUID applicationId);
}
