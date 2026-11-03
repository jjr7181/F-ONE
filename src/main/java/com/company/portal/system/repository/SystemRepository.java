package com.company.portal.system.repository;

import java.util.List;
import java.util.Collection;

import org.springframework.data.jpa.repository.JpaRepository;

import com.company.portal.system.domain.SystemEntity;

public interface SystemRepository extends JpaRepository<SystemEntity, String> {

    List<SystemEntity> findAllByEnabledTrueOrderBySystemIdAsc();

    List<SystemEntity> findAllBySystemIdIn(Collection<String> systemIds);
}
