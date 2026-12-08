package com.company.portal.permission.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.company.portal.permission.domain.UserMenuAuthorizationEntity;

import jakarta.persistence.LockModeType;

public interface UserMenuAuthorizationRepository
        extends JpaRepository<UserMenuAuthorizationEntity, UUID> {

    boolean existsByUserIdAndSystemIdAndMenuCodeAndActiveTrue(
            UUID userId,
            String systemId,
            String menuCode);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select authorization
            from UserMenuAuthorizationEntity authorization
            where authorization.userId = :userId
              and authorization.systemId = :systemId
              and authorization.menuCode = :menuCode
            """)
    Optional<UserMenuAuthorizationEntity> findForUpdate(
            @Param("userId") UUID userId,
            @Param("systemId") String systemId,
            @Param("menuCode") String menuCode);

    List<UserMenuAuthorizationEntity> findAllByUserIdAndActiveTrueOrderBySystemIdAscMenuCodeAsc(
            UUID userId);

    List<UserMenuAuthorizationEntity> findAllByUserIdAndActiveTrue(UUID userId);

    List<UserMenuAuthorizationEntity> findAllByUserIdOrderBySystemIdAscMenuCodeAsc(UUID userId);

    List<UserMenuAuthorizationEntity> findAllBySystemIdAndMenuCode(String systemId, String menuCode);
}
