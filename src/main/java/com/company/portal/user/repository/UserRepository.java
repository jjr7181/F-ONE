package com.company.portal.user.repository;

import java.util.Optional;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.company.portal.user.domain.PortalRole;
import com.company.portal.user.domain.UserEntity;
import com.company.portal.user.domain.UserStatus;

import jakarta.persistence.LockModeType;

public interface UserRepository extends JpaRepository<UserEntity, UUID> {

    Optional<UserEntity> findByLoginId(String loginId);

    boolean existsByLoginId(String loginId);

    List<UserEntity> findAllByStatusOrderByDisplayNameAsc(UserStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from UserEntity u where u.userId = :userId")
    Optional<UserEntity> findByIdForUpdate(@Param("userId") UUID userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from UserEntity u where u.role = :role and u.status = :status")
    List<UserEntity> findByRoleAndStatusForUpdate(
            @Param("role") PortalRole role,
            @Param("status") UserStatus status);
}
