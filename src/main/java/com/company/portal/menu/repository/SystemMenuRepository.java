package com.company.portal.menu.repository;

import java.util.List;
import java.util.Optional;
import java.util.Collection;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.company.portal.menu.domain.SystemMenuEntity;

public interface SystemMenuRepository extends JpaRepository<SystemMenuEntity, UUID> {

    List<SystemMenuEntity> findAllBySystemId(String systemId);

    List<SystemMenuEntity> findAllByActiveTrueOrderBySystemIdAscSortOrderAscMenuCodeAsc();

    List<SystemMenuEntity> findAllBySystemIdInAndMenuCodeIn(
            Collection<String> systemIds,
            Collection<String> menuCodes);

    Page<SystemMenuEntity> findAllBySystemId(String systemId, Pageable pageable);

    Optional<SystemMenuEntity> findBySystemIdAndMenuCode(String systemId, String menuCode);

    List<SystemMenuEntity> findAllBySystemIdAndSynthetic(String systemId, boolean synthetic);
}
