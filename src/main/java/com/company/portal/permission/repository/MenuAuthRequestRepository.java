package com.company.portal.permission.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.company.portal.permission.domain.MenuAuthRequestEntity;
import com.company.portal.permission.domain.MenuAuthRequestStatus;

import jakarta.persistence.LockModeType;

public interface MenuAuthRequestRepository extends JpaRepository<MenuAuthRequestEntity, UUID> {

    long countByUserId(UUID userId);

    long countByStatus(MenuAuthRequestStatus status);

    long countByUserIdAndStatus(UUID userId, MenuAuthRequestStatus status);

    boolean existsByUserIdAndSystemIdAndMenuCodeAndStatus(
            UUID userId,
            String systemId,
            String menuCode,
            MenuAuthRequestStatus status);

    Page<MenuAuthRequestEntity> findAllByUserIdOrderByRequestedAtDesc(
            UUID userId,
            Pageable pageable);

        List<MenuAuthRequestEntity> findAllByUserIdOrderByRequestedAtDesc(UUID userId);

    Page<MenuAuthRequestEntity> findAllByStatusOrderByRequestedAtAsc(
            MenuAuthRequestStatus status,
            Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select request from MenuAuthRequestEntity request where request.requestId = :requestId")
    Optional<MenuAuthRequestEntity> findByIdForUpdate(@Param("requestId") UUID requestId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<MenuAuthRequestEntity> findFirstByUserIdAndSystemIdAndMenuCodeAndStatusOrderByProcessedAtDesc(
            UUID userId,
            String systemId,
            String menuCode,
            MenuAuthRequestStatus status);

    List<MenuAuthRequestEntity> findAllByUserIdAndStatusOrderBySystemIdAscMenuCodeAsc(
            UUID userId,
            MenuAuthRequestStatus status);
}
