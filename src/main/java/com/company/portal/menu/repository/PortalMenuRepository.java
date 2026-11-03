package com.company.portal.menu.repository;

import java.util.List;
import java.util.Collection;
import java.util.UUID;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.company.portal.menu.domain.PortalMenuEntity;

public interface PortalMenuRepository extends JpaRepository<PortalMenuEntity, UUID> {

    List<PortalMenuEntity> findAllBySystemId(String systemId);

    List<PortalMenuEntity> findAllBySystemIdIn(Collection<String> systemIds);

    List<PortalMenuEntity> findAllBySystemIdInAndMenuCodeIn(
            Collection<String> systemIds,
            Collection<String> menuCodes);

    Optional<PortalMenuEntity> findBySystemIdAndMenuCode(String systemId, String menuCode);
}
