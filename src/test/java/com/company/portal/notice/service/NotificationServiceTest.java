package com.company.portal.notice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import com.company.portal.common.exception.ApiException;
import com.company.portal.common.exception.ErrorCode;
import com.company.portal.notice.domain.NotificationEntity;
import com.company.portal.notice.repository.NotificationRepository;

class NotificationServiceTest {

    private static final UUID USER_ID = UUID.fromString("612c2a43-5664-4a2a-a699-442df7224373");
    private static final UUID NOTICE_ID = UUID.fromString("d4414201-2be0-4b79-bc31-a20898787195");
    private static final UUID NOTIFICATION_ID = UUID.fromString("9fe90d8e-0a59-466c-9e03-971aeb8bf55b");
    private static final Instant NOW = Instant.parse("2026-11-03T00:00:00Z");

    private final NotificationRepository notificationRepository = mock(NotificationRepository.class);
    private final NotificationService service = new NotificationService(
            notificationRepository,
            Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void listsOnlyOwnedNotificationsAndUnreadCount() {
        NotificationEntity notification = new NotificationEntity(USER_ID, NOTICE_ID, "Announcement");
        when(notificationRepository.findAllByUserId(eq(USER_ID), any(Pageable.class)))
                .thenReturn(new PageImpl<>(java.util.List.of(notification)));
        when(notificationRepository.countByUserIdAndReadAtIsNull(USER_ID)).thenReturn(2L);

        var result = service.findMyNotifications(USER_ID, 0, 10);

        assertEquals(2L, result.unreadCount());
        assertEquals(1, result.notifications().content().size());
        assertEquals("Announcement", result.notifications().content().getFirst().title());
    }

    @Test
    void marksOwnedNotificationReadIdempotently() {
        NotificationEntity notification = new NotificationEntity(USER_ID, NOTICE_ID, "Announcement");
        when(notificationRepository.findByIdAndUserIdForUpdate(NOTIFICATION_ID, USER_ID))
                .thenReturn(Optional.of(notification));

        var firstResult = service.markAsRead(USER_ID, NOTIFICATION_ID);
        Instant firstReadAt = firstResult.readAt();
        var secondResult = service.markAsRead(USER_ID, NOTIFICATION_ID);

        assertEquals(NOW, firstReadAt);
        assertEquals(firstReadAt, secondResult.readAt());
        assertEquals(true, secondResult.read());
        verify(notificationRepository, org.mockito.Mockito.times(2))
                .findByIdAndUserIdForUpdate(NOTIFICATION_ID, USER_ID);
    }

    @Test
    void doesNotAllowReadingAnotherUsersNotification() {
        when(notificationRepository.findByIdAndUserIdForUpdate(NOTIFICATION_ID, USER_ID))
                .thenReturn(Optional.empty());

        ApiException exception = org.junit.jupiter.api.Assertions.assertThrows(
                ApiException.class,
                () -> service.markAsRead(USER_ID, NOTIFICATION_ID));

        assertEquals(ErrorCode.NOTIFICATION_NOT_FOUND, exception.errorCode());
    }
}
