package com.company.portal.notice.service;

import java.time.Clock;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.company.portal.common.exception.ApiException;
import com.company.portal.common.exception.ErrorCode;
import com.company.portal.common.response.PageResponse;
import com.company.portal.notice.domain.NotificationEntity;
import com.company.portal.notice.dto.NotificationListView;
import com.company.portal.notice.dto.NotificationView;
import com.company.portal.notice.repository.NotificationRepository;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final Clock clock;

    public NotificationService(NotificationRepository notificationRepository, Clock clock) {
        this.notificationRepository = notificationRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public NotificationListView findMyNotifications(UUID userId, int page, int size) {
        Page<NotificationView> notifications = notificationRepository.findAllByUserId(
                        userId,
                        PageRequest.of(page, size, Sort.by(
                                Sort.Order.desc("createdAt"),
                                Sort.Order.desc("notificationId"))))
                .map(NotificationView::from);
        return NotificationListView.from(
                PageResponse.from(notifications, notifications.getContent()),
                notificationRepository.countByUserIdAndReadAtIsNull(userId));
    }

    @Transactional
    public NotificationView markAsRead(UUID userId, UUID notificationId) {
        NotificationEntity notification = notificationRepository
                .findByIdAndUserIdForUpdate(notificationId, userId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOTIFICATION_NOT_FOUND));
        notification.markRead(clock.instant());
        return NotificationView.from(notification);
    }
}
