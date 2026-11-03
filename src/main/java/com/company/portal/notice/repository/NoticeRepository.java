package com.company.portal.notice.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.company.portal.notice.domain.NoticeEntity;

import jakarta.persistence.LockModeType;

public interface NoticeRepository extends JpaRepository<NoticeEntity, UUID> {

    Page<NoticeEntity> findAllByDeletedFalse(Pageable pageable);

    Page<NoticeEntity> findAll(Pageable pageable);

    Optional<NoticeEntity> findByNoticeIdAndDeletedFalse(UUID noticeId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select notice from NoticeEntity notice where notice.noticeId = :noticeId")
    Optional<NoticeEntity> findByIdForUpdate(@Param("noticeId") UUID noticeId);
}
