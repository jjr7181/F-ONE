package com.company.portal.notice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.Pageable;

import com.company.portal.common.exception.ApiException;
import com.company.portal.common.exception.ErrorCode;
import com.company.portal.notice.domain.NoticeEntity;
import com.company.portal.notice.domain.NotificationEntity;
import com.company.portal.notice.dto.SaveNoticeRequest;
import com.company.portal.notice.repository.NoticeRepository;
import com.company.portal.notice.repository.NotificationRepository;
import com.company.portal.user.domain.UserEntity;
import com.company.portal.user.domain.UserStatus;
import com.company.portal.user.repository.UserRepository;

class NoticeServiceTest {

    private static final UUID ADMIN_ID = UUID.fromString("4061e1ea-3d93-4a52-98fc-c2563ad992a1");
    private static final UUID ACTIVE_USER_ID = UUID.fromString("612c2a43-5664-4a2a-a699-442df7224373");

    private final NoticeRepository noticeRepository = mock(NoticeRepository.class);
    private final NotificationRepository notificationRepository = mock(NotificationRepository.class);
    private final UserRepository userRepository = mock(UserRepository.class);
    private final NoticeContentSanitizer contentSanitizer = new NoticeContentSanitizer();
    private final NoticeService service =
            new NoticeService(noticeRepository, notificationRepository, userRepository, contentSanitizer);

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void creatingNoticeBroadcastsNotificationsOnlyToActiveUsers() {
        UserEntity activeUser = mock(UserEntity.class);
        when(activeUser.getUserId()).thenReturn(ACTIVE_USER_ID);
        when(noticeRepository.saveAndFlush(any(NoticeEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(userRepository.findAllByStatusOrderByDisplayNameAsc(UserStatus.ACTIVE))
                .thenReturn(List.of(activeUser));

        var result = service.createNotice(
                ADMIN_ID,
                new SaveNoticeRequest("Maintenance", "Scheduled maintenance", true));

        assertNotNull(result.noticeId());
        assertEquals("Maintenance", result.title());
        assertTrue(result.pinned());
        assertFalse(result.deleted());
        verify(userRepository).findAllByStatusOrderByDisplayNameAsc(UserStatus.ACTIVE);

        ArgumentCaptor<Iterable<NotificationEntity>> notificationsCaptor =
                ArgumentCaptor.forClass(Iterable.class);
        verify(notificationRepository).saveAll(notificationsCaptor.capture());
        List<NotificationEntity> notifications = toList(notificationsCaptor.getValue());
        assertEquals(1, notifications.size());
        assertEquals(ACTIVE_USER_ID, notifications.getFirst().getUserId());
        assertEquals(result.noticeId(), notifications.getFirst().getNoticeId());
        assertEquals("Maintenance", notifications.getFirst().getTitle());
    }

    @Test
    void publicNoticeLookupDoesNotExposeSoftDeletedNotice() {
        UUID noticeId = UUID.randomUUID();
        when(noticeRepository.findByNoticeIdAndDeletedFalse(noticeId)).thenReturn(Optional.empty());

        ApiException exception = assertThrows(
                ApiException.class,
                () -> service.findPublishedNotice(noticeId));

        assertEquals(ErrorCode.NOTICE_NOT_FOUND, exception.errorCode());
    }

    @Test
    void deletionIsLogicalAndPublicListingFiltersDeletedNotices() {
        NoticeEntity notice = new NoticeEntity("title", "body", false, ADMIN_ID);
        when(noticeRepository.findByIdForUpdate(notice.getNoticeId())).thenReturn(Optional.of(notice));
        when(noticeRepository.findAllByDeletedFalse(any(Pageable.class)))
                .thenReturn(org.springframework.data.domain.Page.empty());

        var deleted = service.deleteNotice(ADMIN_ID, notice.getNoticeId());
        service.findPublishedNotices(0, 20);

        assertTrue(deleted.deleted());
        assertEquals(ADMIN_ID, notice.getUpdatedBy());
        verify(noticeRepository).findAllByDeletedFalse(any(Pageable.class));
    }

    private List<NotificationEntity> toList(Iterable<NotificationEntity> notifications) {
        return java.util.stream.StreamSupport.stream(notifications.spliterator(), false).toList();
    }
}
