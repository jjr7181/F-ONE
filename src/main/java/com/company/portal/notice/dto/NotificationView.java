package com.company.portal.notice.dto;

import java.time.Instant;
import java.util.UUID;

import com.company.portal.notice.domain.NotificationEntity;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "로그인 사용자 본인의 알림")
public record NotificationView(
        @Schema(description = "알림 ID")
        UUID notificationId,
        @Schema(description = "연결된 공지사항 ID")
        UUID noticeId,
        @Schema(description = "알림 제목 스냅샷")
        String title,
        @Schema(description = "알림 생성 시각")
        Instant createdAt,
        @Schema(description = "읽음 처리 시각. null이면 미확인 상태")
        Instant readAt,
        @Schema(description = "읽음 여부")
        boolean read) {

    public static NotificationView from(NotificationEntity notification) {
        return new NotificationView(
                notification.getNotificationId(),
                notification.getNoticeId(),
                notification.getTitle(),
                notification.getCreatedAt(),
                notification.getReadAt(),
                notification.getReadAt() != null);
    }
}
