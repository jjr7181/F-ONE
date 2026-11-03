package com.company.portal.menu.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.company.portal.menu.domain.MenuSyncRunEntity;

public interface MenuSyncRunRepository extends JpaRepository<MenuSyncRunEntity, UUID> {

    List<MenuSyncRunEntity> findAllBySystemIdOrderByStartedAtDesc(String systemId, Pageable pageable);

    Optional<MenuSyncRunEntity> findBySystemIdAndSyncRunId(String systemId, UUID syncRunId);
}
