package com.company.portal.notice.dto;

import java.util.List;

import com.company.portal.common.response.PageResponse;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "사용자 알림 목록과 미읽음 건수")
public record NotificationListView(
        PageResponse<NotificationView> notifications,
        @Schema(description = "현재 사용자의 미읽음 알림 수")
        long unreadCount) {

    public static NotificationListView from(
            PageResponse<NotificationView> notifications,
            long unreadCount) {
        return new NotificationListView(notifications, unreadCount);
    }
}
