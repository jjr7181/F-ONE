package com.company.portal.notice.service;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.company.portal.common.exception.ApiException;
import com.company.portal.common.exception.ErrorCode;
import com.company.portal.notice.domain.NoticeEntity;
import com.company.portal.notice.domain.NotificationEntity;
import com.company.portal.notice.dto.NoticeView;
import com.company.portal.notice.dto.SaveNoticeRequest;
import com.company.portal.notice.repository.NoticeRepository;
import com.company.portal.notice.repository.NotificationRepository;
import com.company.portal.user.domain.UserStatus;
import com.company.portal.user.repository.UserRepository;

@Service
public class NoticeService {

    private final NoticeRepository noticeRepository;
    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final NoticeContentSanitizer contentSanitizer;

    public NoticeService(
            NoticeRepository noticeRepository,
            NotificationRepository notificationRepository,
            UserRepository userRepository,
            NoticeContentSanitizer contentSanitizer) {
        this.noticeRepository = noticeRepository;
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
        this.contentSanitizer = contentSanitizer;
    }

    @Transactional(readOnly = true)
    public Page<NoticeView> findPublishedNotices(int page, int size) {
        return noticeRepository.findAllByDeletedFalse(noticePageable(page, size))
                .map(NoticeView::from);
    }

    @Transactional(readOnly = true)
    public NoticeView findPublishedNotice(UUID noticeId) {
        return NoticeView.from(noticeRepository.findByNoticeIdAndDeletedFalse(noticeId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOTICE_NOT_FOUND)));
    }

    @Transactional(readOnly = true)
    public Page<NoticeView> findAdminNotices(int page, int size) {
        return noticeRepository.findAll(noticePageable(page, size))
                .map(NoticeView::from);
    }

    @Transactional(readOnly = true)
    public NoticeView findAdminNotice(UUID noticeId) {
        return NoticeView.from(noticeRepository.findById(noticeId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOTICE_NOT_FOUND)));
    }

    @Transactional
    public NoticeView createNotice(UUID adminUserId, SaveNoticeRequest request) {
        NoticeEntity notice = noticeRepository.saveAndFlush(new NoticeEntity(
                request.title(),
                contentSanitizer.sanitize(request.content()),
                Boolean.TRUE.equals(request.pinned()),
                adminUserId));
        var activeUsers = userRepository.findAllByStatusOrderByDisplayNameAsc(UserStatus.ACTIVE);
        notificationRepository.saveAll(activeUsers.stream()
                .map(user -> new NotificationEntity(user.getUserId(), notice.getNoticeId(), notice.getTitle()))
                .toList());
        return NoticeView.from(notice);
    }

    @Transactional
    public NoticeView updateNotice(UUID adminUserId, UUID noticeId, SaveNoticeRequest request) {
        NoticeEntity notice = noticeRepository.findByIdForUpdate(noticeId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOTICE_NOT_FOUND));
        if (notice.isDeleted()) {
            throw new ApiException(ErrorCode.NOTICE_NOT_FOUND);
        }
        notice.update(request.title(), contentSanitizer.sanitize(request.content()), request.pinned(), adminUserId);
        return NoticeView.from(notice);
    }

    @Transactional
    public NoticeView deleteNotice(UUID adminUserId, UUID noticeId) {
        NoticeEntity notice = noticeRepository.findByIdForUpdate(noticeId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOTICE_NOT_FOUND));
        if (notice.isDeleted()) {
            throw new ApiException(ErrorCode.NOTICE_NOT_FOUND);
        }
        notice.softDelete(adminUserId);
        return NoticeView.from(notice);
    }

    private PageRequest noticePageable(int page, int size) {
        return PageRequest.of(
                page,
                size,
                Sort.by(
                        Sort.Order.desc("pinned"),
                        Sort.Order.desc("createdAt"),
                        Sort.Order.desc("noticeId")));
    }
}
