package com.company.portal.notice.controller;

import java.util.UUID;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.company.portal.common.response.ApiResponse;
import com.company.portal.notice.dto.NotificationListView;
import com.company.portal.notice.dto.NotificationView;
import com.company.portal.notice.service.NotificationService;
import com.company.portal.user.service.PortalUserPrincipal;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.RequestParam;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

@Validated
@RestController
@RequestMapping("/api/v1/me/notifications")
@SecurityRequirement(name = "sessionCookie")
@Tag(name = "My Notifications", description = "로그인 사용자 본인의 알림 조회 및 읽음 처리 API")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    @Operation(summary = "내 알림 목록 조회", description = "현재 사용자의 알림과 미읽음 전체 건수를 조회합니다.")
    public ApiResponse<NotificationListView> getMyNotifications(
            @AuthenticationPrincipal PortalUserPrincipal principal,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ApiResponse.success(
                "알림 목록을 조회했습니다.",
                notificationService.findMyNotifications(principal.userId(), page, size));
    }

    @PatchMapping("/{notificationId}/read")
    @SecurityRequirement(name = "csrfToken")
    @Operation(summary = "알림 읽음 처리", description = "현재 사용자의 알림을 읽음 처리합니다. 이미 읽은 알림에 대한 요청도 멱등합니다.")
    public ApiResponse<NotificationView> markAsRead(
            @AuthenticationPrincipal PortalUserPrincipal principal,
            @PathVariable UUID notificationId) {
        return ApiResponse.success(
                "알림을 읽음 처리했습니다.",
                notificationService.markAsRead(principal.userId(), notificationId));
    }
}
