package com.company.portal.user.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.company.portal.user.domain.UserCredentialEntity;

public interface UserCredentialRepository extends JpaRepository<UserCredentialEntity, UUID> {

    Optional<UserCredentialEntity> findByUserId(UUID userId);
}
