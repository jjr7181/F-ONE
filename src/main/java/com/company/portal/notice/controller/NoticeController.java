package com.company.portal.notice.controller;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.company.portal.common.response.ApiResponse;
import com.company.portal.common.response.PageResponse;
import com.company.portal.notice.dto.NoticeView;
import com.company.portal.notice.service.NoticeService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

@Validated
@RestController
@RequestMapping("/api/v1/notices")
@SecurityRequirement(name = "sessionCookie")
@Tag(name = "Notices", description = "로그인 사용자의 공지사항 조회 API")
public class NoticeController {

    private final NoticeService noticeService;

    public NoticeController(NoticeService noticeService) {
        this.noticeService = noticeService;
    }

    @GetMapping
    @Operation(summary = "공지사항 목록 조회", description = "삭제되지 않은 공지를 고정 여부와 등록 시각 순으로 조회합니다.")
    public ApiResponse<PageResponse<NoticeView>> getNotices(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        Page<NoticeView> notices = noticeService.findPublishedNotices(page, size);
        return ApiResponse.success("공지사항 목록을 조회했습니다.", PageResponse.from(notices, notices.getContent()));
    }

    @GetMapping("/{noticeId}")
    @Operation(summary = "공지사항 상세 조회", description = "삭제되지 않은 공지사항의 상세 내용을 조회합니다.")
    public ApiResponse<NoticeView> getNotice(@PathVariable UUID noticeId) {
        return ApiResponse.success("공지사항을 조회했습니다.", noticeService.findPublishedNotice(noticeId));
    }
}
