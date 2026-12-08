package com.company.portal.system.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;

import com.company.portal.system.domain.SystemIntegrationTestEntity;

import jakarta.persistence.LockModeType;

public interface SystemIntegrationTestRepository extends JpaRepository<SystemIntegrationTestEntity, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select test from SystemIntegrationTestEntity test where test.testId = :testId")
    Optional<SystemIntegrationTestEntity> findByIdForUpdate(@Param("testId") UUID testId);
}
