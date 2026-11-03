package com.company.portal.notice.dto;

import java.time.Instant;
import java.util.UUID;

import com.company.portal.notice.domain.NoticeEntity;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "공지사항")
public record NoticeView(
        @Schema(description = "공지사항 ID")
        UUID noticeId,
        @Schema(description = "공지 제목")
        String title,
        @Schema(description = "공지 본문")
        String content,
        @Schema(description = "상단 고정 여부")
        boolean pinned,
        @Schema(description = "삭제 여부. 관리자 응답에서 사용합니다.")
        boolean deleted,
        @Schema(description = "최초 등록 시각")
        Instant createdAt,
        @Schema(description = "최근 수정 시각")
        Instant updatedAt) {

    public static NoticeView from(NoticeEntity notice) {
        return new NoticeView(
                notice.getNoticeId(),
                notice.getTitle(),
                notice.getContent(),
                notice.isPinned(),
                notice.isDeleted(),
                notice.getCreatedAt(),
                notice.getUpdatedAt());
    }
}
