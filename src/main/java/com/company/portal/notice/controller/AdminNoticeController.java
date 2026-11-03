package com.company.portal.notice.controller;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.company.portal.common.response.ApiResponse;
import com.company.portal.common.response.PageResponse;
import com.company.portal.notice.dto.NoticeView;
import com.company.portal.notice.dto.SaveNoticeRequest;
import com.company.portal.notice.service.NoticeService;
import com.company.portal.user.service.PortalUserPrincipal;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

@Validated
@RestController
@RequestMapping("/api/v1/admin/notices")
@SecurityRequirement(name = "sessionCookie")
@Tag(name = "Admin Notices", description = "ADMIN 역할이 필요한 공지사항 관리 API")
public class AdminNoticeController {

    private final NoticeService noticeService;

    public AdminNoticeController(NoticeService noticeService) {
        this.noticeService = noticeService;
    }

    @GetMapping
    @Operation(summary = "관리자 공지사항 목록 조회", description = "삭제된 공지를 포함한 전체 공지사항을 조회합니다.")
    public ApiResponse<PageResponse<NoticeView>> getNotices(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        Page<NoticeView> notices = noticeService.findAdminNotices(page, size);
        return ApiResponse.success("관리자 공지사항 목록을 조회했습니다.", PageResponse.from(notices, notices.getContent()));
    }

    @GetMapping("/{noticeId}")
    @Operation(summary = "관리자 공지사항 상세 조회", description = "삭제 여부를 포함해 공지사항을 조회합니다.")
    public ApiResponse<NoticeView> getNotice(@PathVariable UUID noticeId) {
        return ApiResponse.success("공지사항을 조회했습니다.", noticeService.findAdminNotice(noticeId));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @SecurityRequirement(name = "csrfToken")
    @Operation(
            summary = "공지사항 등록",
            description = "공지 등록 시 생성 시점의 활성 사용자에게 알림을 생성합니다.")
    public ApiResponse<NoticeView> createNotice(
            @AuthenticationPrincipal PortalUserPrincipal principal,
            @Valid @RequestBody SaveNoticeRequest request) {
        return ApiResponse.success("공지사항을 등록했습니다.", noticeService.createNotice(principal.userId(), request));
    }

    @PatchMapping("/{noticeId}")
    @SecurityRequirement(name = "csrfToken")
    @Operation(summary = "공지사항 수정", description = "삭제되지 않은 공지사항의 제목, 본문, 고정 여부를 수정합니다.")
    public ApiResponse<NoticeView> updateNotice(
            @AuthenticationPrincipal PortalUserPrincipal principal,
            @PathVariable UUID noticeId,
            @Valid @RequestBody SaveNoticeRequest request) {
        return ApiResponse.success(
                "공지사항을 수정했습니다.",
                noticeService.updateNotice(principal.userId(), noticeId, request));
    }

    @DeleteMapping("/{noticeId}")
    @SecurityRequirement(name = "csrfToken")
    @Operation(summary = "공지사항 삭제", description = "공지사항을 논리 삭제하여 기존 알림 이력을 보존합니다.")
    public ApiResponse<NoticeView> deleteNotice(
            @AuthenticationPrincipal PortalUserPrincipal principal,
            @PathVariable UUID noticeId) {
        return ApiResponse.success(
                "공지사항을 삭제했습니다.",
                noticeService.deleteNotice(principal.userId(), noticeId));
    }
}
