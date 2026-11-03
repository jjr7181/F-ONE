package com.company.portal.system.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.company.portal.system.domain.UserSystemAccountEntity;

public interface UserSystemAccountRepository extends JpaRepository<UserSystemAccountEntity, UUID> {

    List<UserSystemAccountEntity> findAllByUserIdOrderBySystemIdAsc(UUID userId);

    Optional<UserSystemAccountEntity> findByUserIdAndSystemId(UUID userId, String systemId);
}
