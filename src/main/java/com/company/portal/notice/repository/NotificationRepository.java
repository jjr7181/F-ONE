package com.company.portal.notice.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.company.portal.notice.domain.NotificationEntity;

import jakarta.persistence.LockModeType;

public interface NotificationRepository extends JpaRepository<NotificationEntity, UUID> {

    Page<NotificationEntity> findAllByUserId(UUID userId, Pageable pageable);

    long countByUserIdAndReadAtIsNull(UUID userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select notification
            from NotificationEntity notification
            where notification.notificationId = :notificationId
              and notification.userId = :userId
            """)
    Optional<NotificationEntity> findByIdAndUserIdForUpdate(
            @Param("notificationId") UUID notificationId,
            @Param("userId") UUID userId);
}
