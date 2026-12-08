package com.company.portal.notice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "공지사항 등록 또는 수정")
public record SaveNoticeRequest(
        @NotBlank
        @Size(max = 200)
        @Schema(description = "공지 제목", example = "시스템 점검 안내")
        String title,

        @NotBlank
        @Size(max = 500000)
        @Schema(description = "공지 본문 (서식 포함 HTML)", example = "<p>서비스 점검이 예정되어 있습니다.</p>")
        String content,

        @Schema(description = "상단 고정 여부", example = "false")
        Boolean pinned) {
}
